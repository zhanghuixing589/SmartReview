package org.example.smartreview.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 中文注释：KnowledgeChunk 属于知识库与文档解析模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Data
@TableName("knowledge_chunk")
public class KnowledgeChunk {

    private Long id;
    private Long knowledgeItemId;
    private Integer pageNo;
    private String chunkText;
    private String chunkSummary;
    private String chunkType;
    private Integer sortNo;
    private String chunkHash;
    private Integer tokenCount;
    private BigDecimal extractConfidence;
    private String sourceParser;
    private String indexedStatus;
    private OffsetDateTime createdAt;
}
