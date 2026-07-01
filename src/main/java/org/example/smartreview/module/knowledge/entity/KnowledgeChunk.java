package org.example.smartreview.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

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
