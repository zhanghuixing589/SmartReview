package org.example.smartreview.module.search.dto;

import java.time.OffsetDateTime;

public record SearchHistoryItem(
        Long id,
        Long taskId,
        String queryText,
        String searchType,
        Integer resultCount,
        OffsetDateTime createdAt
) {
}
