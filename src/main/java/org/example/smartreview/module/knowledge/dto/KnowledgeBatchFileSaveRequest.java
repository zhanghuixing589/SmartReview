package org.example.smartreview.module.knowledge.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class KnowledgeBatchFileSaveRequest {

    private String knowledgeType;
    private List<KnowledgeBatchFileSaveItem> files = new ArrayList<>();
}
