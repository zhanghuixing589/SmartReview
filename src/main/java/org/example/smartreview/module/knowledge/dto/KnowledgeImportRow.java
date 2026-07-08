package org.example.smartreview.module.knowledge.dto;

import lombok.Data;

/**
 * 中文注释：KnowledgeImportRow 属于知识库与文档解析模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Data
public class KnowledgeImportRow {

    private int rowNumber;
    private Long knowledgeItemId;
    private Long fileId;
    private String fileName;
    private KnowledgeItemRequest request;
}
