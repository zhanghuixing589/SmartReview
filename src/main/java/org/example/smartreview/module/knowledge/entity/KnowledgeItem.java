package org.example.smartreview.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * 中文注释：KnowledgeItem 属于知识库与文档解析模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Data
@TableName("knowledge_item")
public class KnowledgeItem {

    private Long id;
    private Long fileId;
    private String knowledgeType;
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
    private Long createdBy;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
