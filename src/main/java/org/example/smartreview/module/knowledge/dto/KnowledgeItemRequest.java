package org.example.smartreview.module.knowledge.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import lombok.Data;

/**
 * 中文注释：KnowledgeItemRequest 属于知识库与文档解析模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Data
public class KnowledgeItemRequest {

    private Long fileId;

    @NotBlank(message = "knowledgeType is required")
    private String knowledgeType;

    @NotBlank(message = "title is required")
    private String title;

    private String drawingCode;
    private String drawingName;
    private String projectName;
    private String contractNo;
    private String version;
    private LocalDate publishDate;
    private String professionalCode;
    private String disciplineName;
    private String systemCode;
    private String systemSource;
    private String author;
    private String keywords;
    private String summary;
    private String effectiveStatus;
    private LocalDate effectiveDate;
    private LocalDate expireDate;
    private String reviewStatus;
    private Integer status;
}
