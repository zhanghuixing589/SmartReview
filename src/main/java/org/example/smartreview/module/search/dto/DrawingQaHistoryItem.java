package org.example.smartreview.module.search.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record DrawingQaHistoryItem(
        Long taskId,
        Long qaRecordId,
        Long knowledgeItemId,
        String status,
        String question,
        String answer,
        List<DrawingReferenceLocation> locations,
        String errorMessage,
        OffsetDateTime createdAt
) {
}
