package org.example.smartreview.module.knowledge.dto;

import lombok.Data;

/**
 * 中文注释：KnowledgeBatchFileSaveItem 属于知识库与文档解析模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Data
public class KnowledgeBatchFileSaveItem {

    private String fileName;
    private String fileExt;
    private Long fileSize;
    private Long fileId;
    private Long knowledgeItemId;
    private Integer progress;
    private String status;
    private String message;
}
