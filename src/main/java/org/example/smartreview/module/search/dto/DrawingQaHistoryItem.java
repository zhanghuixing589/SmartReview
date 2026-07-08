package org.example.smartreview.module.search.dto;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 中文注释：DrawingQaHistoryItem 属于图纸智能快查与专业问答模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。 该模块会衔接检索、问答和定位引用，需要明确前后端约定及 AI 结果可信边界。
 */
public record DrawingQaHistoryItem(
        Long taskId,
        Long qaRecordId,
        Long knowledgeItemId,
        String status,
        String question,
        String answer,
        List<DrawingReferenceLocation> locations,
        String errorMessage,
        OffsetDateTime createdAt
) {
}
