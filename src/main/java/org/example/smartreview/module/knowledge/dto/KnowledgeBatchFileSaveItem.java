package org.example.smartreview.module.knowledge.dto;

import lombok.Data;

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
