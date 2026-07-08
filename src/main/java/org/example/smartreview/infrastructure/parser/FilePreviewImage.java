package org.example.smartreview.infrastructure.parser;

/**
 * 中文注释：FilePreviewImage 属于文档解析基础设施模块，封装外部基础设施或底层能力，业务模块通过它获得存储、解析或向量能力。
 */
public record FilePreviewImage(
        Long fileId,
        String fileName,
        String imageFormat,
        byte[] imageBytes
) {
}
