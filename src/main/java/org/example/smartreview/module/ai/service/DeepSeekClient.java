package org.example.smartreview.module.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.example.smartreview.module.ai.mapper.dto.AiReferenceLocation;
import org.example.smartreview.module.ai.mapper.dto.DeepSeekQaResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * 中文注释：DeepSeekClient 是当前业务唯一真正调用大模型的后端出口。
 * 之所以把它放在 AI 包里，是为了让图纸业务只关心“问模型并拿到结构化结果”，不关心 HTTP、鉴权、错误码和 JSON 解析细节。
 */
@Service
public class DeepSeekClient {

    /** 中文注释：RestClient 负责发 HTTP 请求，集中放在这里可以避免业务服务层到处拼 DeepSeek URL 和 Header。 */
    private final RestClient restClient;
    /** 中文注释：ObjectMapper 用来解析 DeepSeek 原始 JSON 响应，也用来解析模型回答里嵌套的 JSON 字符串。 */
    private final ObjectMapper objectMapper;
    /** 中文注释：apiKey 从配置或环境变量注入，避免把密钥写进代码仓库。 */
    private final String apiKey;
    /** 中文注释：model 做成配置项，是为了后续切换 deepseek-chat 或其他模型时不用改业务代码。 */
    private final String model;

    public DeepSeekClient(
            ObjectMapper objectMapper,
            @Value("${smart-review.deepseek.base-url:https://api.deepseek.com}") String baseUrl,
            @Value("${smart-review.deepseek.api-key:${DEEPSEEK_API_KEY:${AI_API_KEY:}}}") String apiKey,
            @Value("${smart-review.deepseek.model:deepseek-chat}") String model
    ) {
        // 中文注释：复用 Spring 全局 ObjectMapper，保证日期、JSON 规则和项目其他接口保持一致。
        this.objectMapper = objectMapper;
        // 中文注释：RestClient 在构造器里创建一次即可，避免每次问答都重复配置 baseUrl 和超时参数。
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new org.springframework.http.client.SimpleClientHttpRequestFactory() {{
                    // 中文注释：连接超时短一点，快速识别网络不可达；读取超时长一点，给大模型生成回答留时间。
                    setConnectTimeout(Duration.ofSeconds(10));
                    setReadTimeout(Duration.ofSeconds(90));
                }})
                .build();
        // 中文注释：保存构造参数，ask 方法每次请求时复用，避免调用方重复传模型配置。
        this.apiKey = apiKey;
        this.model = model;
    }

    public DeepSeekQaResult ask(String systemPrompt, String userPrompt) {
        // 中文注释：没有密钥时立即失败，原因是继续发请求只会得到鉴权错误，还会让排查范围变大。
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("deepseek_api_key_missing");
        }
        // 中文注释：systemPrompt 放规则，userPrompt 放图纸上下文和问题，这样调用方能清楚区分“模型行为约束”和“用户输入”。
        // 中文注释：response_format 要求 json_object，是为了让 answer 和 locations 能稳定映射到 DTO。
        Map<String, Object> request = Map.of(
                "model", model,
                "stream", false,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );
        String response;
        try {
            // 中文注释：这里调用 /chat/completions，是因为 DeepSeek 的问答接口兼容 OpenAI Chat Completions 结构。
            response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(request)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException e) {
            // 中文注释：HTTP 层错误先转成业务错误码，调用方只需要处理 unauthorized/rate_limit 等稳定类型。
            throw new IllegalStateException(errorCode(e), e);
        }
        // 中文注释：DeepSeek 外层响应不是最终业务结果，必须先抽出 choices[0].message.content。
        String content = extractContent(response);
        // 中文注释：content 里才是模型按提示词返回的 answer/locations 结构。
        return parseContent(content);
    }

    private String errorCode(RestClientResponseException e) {
        // 中文注释：401/403 都表示密钥不可用，对前端统一成 unauthorized 更容易展示和统计。
        if (e.getStatusCode().value() == 401 || e.getStatusCode().value() == 403) {
            return "unauthorized";
        }
        // 中文注释：402 和响应体里的 insufficient balance 都归为余额不足，方便运营侧判断是不是账户问题。
        if (e.getStatusCode().value() == 402) {
            return "insufficient_balance";
        }
        // 中文注释：429 表示限流，和普通调用失败分开，后续可以针对它做重试或降频。
        if (e.getStatusCode().value() == 429) {
            return "rate_limit";
        }
        String body = e.getResponseBodyAsString();
        if (body != null && body.toLowerCase().contains("insufficient balance")) {
            return "insufficient_balance";
        }
        // 中文注释：其他无法细分的异常统一成 ai_call_failed，避免把第三方原始错误泄露到业务层。
        return "ai_call_failed";
    }

    private String extractContent(String response) {
        try {
            // 中文注释：DeepSeek 的回答正文在 choices[0].message.content，外层字段只描述本次模型调用。
            JsonNode root = objectMapper.readTree(response);
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (content.isTextual()) {
                return content.asText();
            }
        } catch (Exception e) {
            // 中文注释：解析失败说明第三方响应格式不符合预期，调用方需要把任务标记为 invalid_response。
            throw new IllegalStateException("invalid_response", e);
        }
        // 中文注释：content 不是文本时也视为无效响应，因为后续无法解析 answer 和 locations。
        throw new IllegalStateException("invalid_response");
    }

    private DeepSeekQaResult parseContent(String content) {
        // 中文注释：先去掉 markdown 代码块，原因是模型即使被要求 JSON，也可能包一层 ```json。
        String normalized = stripJsonFence(content);
        try {
            // 中文注释：模型回答必须解析成 JSON，answer 给前端展示，locations 交给业务层二次可信校验。
            JsonNode root = objectMapper.readTree(normalized);
            String answer = root.path("answer").asText(content);
            List<AiReferenceLocation> locations = new ArrayList<>();
            for (JsonNode location : root.path("locations")) {
                // 中文注释：坐标保持字符串是为了避免 BigDecimal 精度和前端 PDF 坐标序列化出现差异。
                locations.add(new AiReferenceLocation(
                        textOrNull(location, "label"),
                        intOrNull(location, "pageNo"),
                        decimalText(location, "x"),
                        decimalText(location, "y"),
                        decimalText(location, "width"),
                        decimalText(location, "height"),
                        textOrNull(location, "locateText")
                ));
            }
            return new DeepSeekQaResult(answer, locations);
        } catch (Exception e) {
            // 中文注释：如果模型没有按 JSON 返回，仍保留正文作为回答，但清空 locations，避免使用不可信定位。
            return new DeepSeekQaResult(content, List.of());
        }
    }

    private String stripJsonFence(String content) {
        // 中文注释：null 按空字符串处理，避免后续 trim 空指针。
        String trimmed = content == null ? "" : content.trim();
        if (trimmed.startsWith("```")) {
            // 中文注释：去掉 code fence 后才能交给 ObjectMapper 读取真实 JSON。
            trimmed = trimmed.replaceFirst("^```(?:json)?\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        return trimmed;
    }

    private String textOrNull(JsonNode node, String field) {
        // 中文注释：缺失字段统一转 null，避免把 Jackson 的 MissingNode 文本误当成真实定位标签。
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asText();
    }

    private Integer intOrNull(JsonNode node, String field) {
        // 中文注释：页码必须是整数才保留，模型返回其他类型时交给业务层视为无定位。
        JsonNode value = node.path(field);
        return value.isInt() ? value.asInt() : null;
    }

    private String decimalText(JsonNode node, String field) {
        // 中文注释：坐标字段以文本透传，原因是前端高亮需要和数据库里的坐标字符串稳定匹配。
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asText();
    }
}
