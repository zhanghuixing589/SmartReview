package org.example.smartreview.module.knowledge.dto;

import lombok.Data;

@Data
public class KnowledgeImportRow {

    private int rowNumber;
    private Long knowledgeItemId;
    private Long fileId;
    private String fileName;
    private KnowledgeItemRequest request;
}
