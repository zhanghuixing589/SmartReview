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

@Service
public class DeepSeekClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public DeepSeekClient(
            ObjectMapper objectMapper,
            @Value("${smart-review.deepseek.base-url:https://api.deepseek.com}") String baseUrl,
            @Value("${smart-review.deepseek.api-key:${DEEPSEEK_API_KEY:${AI_API_KEY:}}}") String apiKey,
            @Value("${smart-review.deepseek.model:deepseek-chat}") String model
    ) {
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new org.springframework.http.client.SimpleClientHttpRequestFactory() {{
                    setConnectTimeout(Duration.ofSeconds(10));
                    setReadTimeout(Duration.ofSeconds(90));
                }})
                .build();
        this.apiKey = apiKey;
        this.model = model;
    }

    public DeepSeekQaResult ask(String systemPrompt, String userPrompt) {
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("deepseek_api_key_missing");
        }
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
            response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(request)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException e) {
            throw new IllegalStateException(errorCode(e), e);
        }
        String content = extractContent(response);
        return parseContent(content);
    }

    private String errorCode(RestClientResponseException e) {
        if (e.getStatusCode().value() == 401 || e.getStatusCode().value() == 403) {
            return "unauthorized";
        }
        if (e.getStatusCode().value() == 402) {
            return "insufficient_balance";
        }
        if (e.getStatusCode().value() == 429) {
            return "rate_limit";
        }
        String body = e.getResponseBodyAsString();
        if (body != null && body.toLowerCase().contains("insufficient balance")) {
            return "insufficient_balance";
        }
        return "ai_call_failed";
    }

    private String extractContent(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (content.isTextual()) {
                return content.asText();
            }
        } catch (Exception e) {
            throw new IllegalStateException("invalid_response", e);
        }
        throw new IllegalStateException("invalid_response");
    }

    private DeepSeekQaResult parseContent(String content) {
        String normalized = stripJsonFence(content);
        try {
            JsonNode root = objectMapper.readTree(normalized);
            String answer = root.path("answer").asText(content);
            List<AiReferenceLocation> locations = new ArrayList<>();
            for (JsonNode location : root.path("locations")) {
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
            return new DeepSeekQaResult(content, List.of());
        }
    }

    private String stripJsonFence(String content) {
        String trimmed = content == null ? "" : content.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```(?:json)?\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        return trimmed;
    }

    private String textOrNull(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asText();
    }

    private Integer intOrNull(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isInt() ? value.asInt() : null;
    }

    private String decimalText(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asText();
    }
}
