package org.example.smartreview.module.knowledge.dto;

import lombok.Data;
import org.springframework.core.io.Resource;

/**
 * 中文注释：KnowledgePreviewResource 属于知识库与文档解析模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Data
public class KnowledgePreviewResource {

    private String fileName;
    private String contentType;
    private Resource resource;

    public static KnowledgePreviewResource of(String fileName, String contentType, Resource resource) {
        KnowledgePreviewResource preview = new KnowledgePreviewResource();
        preview.setFileName(fileName);
        preview.setContentType(contentType);
        preview.setResource(resource);
        return preview;
    }
}
