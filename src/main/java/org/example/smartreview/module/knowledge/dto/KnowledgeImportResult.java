package org.example.smartreview.module.knowledge.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class KnowledgeImportResult {

    private int successCount;
    private int failureCount;
    private List<String> messages = new ArrayList<>();

    public static KnowledgeImportResult of(int successCount, int failureCount, List<String> messages) {
        KnowledgeImportResult result = new KnowledgeImportResult();
        result.setSuccessCount(successCount);
        result.setFailureCount(failureCount);
        result.setMessages(messages == null ? new ArrayList<>() : new ArrayList<>(messages));
        return result;
    }
}
