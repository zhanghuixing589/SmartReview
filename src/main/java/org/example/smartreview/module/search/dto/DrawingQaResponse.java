package org.example.smartreview.module.search.dto;

import java.util.List;

public record DrawingQaResponse(
        Long taskId,
        Long qaRecordId,
        Long knowledgeItemId,
        String status,
        String answer,
        List<DrawingReferenceLocation> locations,
        String errorMessage
) {
}
