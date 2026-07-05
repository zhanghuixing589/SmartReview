package org.example.smartreview.module.ai.mapper.dto;

public record AiReferenceLocation(
        String label,
        Integer pageNo,
        String x,
        String y,
        String width,
        String height,
        String locateText
) {
}
