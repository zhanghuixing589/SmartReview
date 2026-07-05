package org.example.smartreview.module.search.dto;

import java.time.LocalDate;
import java.util.List;

public record DrawingDetailResponse(
        Long knowledgeItemId,
        Long fileId,
        String title,
        String drawingCode,
        String drawingName,
        String projectName,
        String contractNo,
        String version,
        LocalDate publishDate,
        String professionalCode,
        String disciplineName,
        String systemCode,
        String systemSource,
        String author,
        String keywords,
        String summary,
        String effectiveStatus,
        String reviewStatus,
        boolean previewAvailable,
        List<DrawingReferenceLocation> locations
) {
}
