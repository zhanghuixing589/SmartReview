package org.example.smartreview.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.OffsetDateTime;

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
