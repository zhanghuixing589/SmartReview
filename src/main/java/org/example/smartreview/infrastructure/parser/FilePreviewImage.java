package org.example.smartreview.infrastructure.parser;

public record FilePreviewImage(
        Long fileId,
        String fileName,
        String imageFormat,
        byte[] imageBytes
) {
}
