package org.example.smartreview.module.knowledge.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import lombok.Data;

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
