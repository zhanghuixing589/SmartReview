package org.example.smartreview.module.ai.mapper.dto;

import java.util.List;

/**
 * 中文注释：DeepSeekQaResult 是 DeepSeekClient 对外返回的稳定结构。
 * 这样业务层只处理 answer 和 locations，不需要知道 DeepSeek 原始响应里的 choices/message/content。
 */
public record DeepSeekQaResult(
        /** 中文注释：answer 是最终给用户看的回答正文，解析失败时也会尽量保留模型原文。 */
        String answer,
        /** 中文注释：locations 是模型建议引用点，业务层必须再次过滤后才能交给前端高亮。 */
        List<AiReferenceLocation> locations
) {
}
