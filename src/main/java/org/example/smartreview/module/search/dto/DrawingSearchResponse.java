package org.example.smartreview.module.search.dto;

import java.util.List;

public record DrawingSearchResponse(
        Long taskId,
        String queryText,
        int total,
        long durationMs,
        List<DrawingSearchResultItem> records
) {
}
