package org.example.smartreview.module.ai.mapper.dto;

import java.util.List;

public record DeepSeekQaResult(
        String answer,
        List<AiReferenceLocation> locations
) {
}
