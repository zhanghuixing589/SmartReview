package org.example.smartreview.module.knowledge.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * 中文注释：KnowledgeImportResult 属于知识库与文档解析模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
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
