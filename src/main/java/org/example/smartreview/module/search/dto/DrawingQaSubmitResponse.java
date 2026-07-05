package org.example.smartreview.module.search.dto;

public record DrawingQaSubmitResponse(
        Long taskId,
        Long qaRecordId,
        String status
) {
}
