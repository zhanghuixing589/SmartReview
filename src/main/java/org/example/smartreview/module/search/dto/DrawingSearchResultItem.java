package org.example.smartreview.module.search.dto;

import java.math.BigDecimal;
import java.util.List;

public record DrawingSearchResultItem(
        Long resultId,
        Long knowledgeItemId,
        String title,
        String drawingCode,
        String drawingName,
        String projectName,
        String version,
        String professionalCode,
        BigDecimal relevanceScore,
        Integer rankNo,
        boolean favorite,
        List<DrawingReferenceLocation> locations
) {
}
