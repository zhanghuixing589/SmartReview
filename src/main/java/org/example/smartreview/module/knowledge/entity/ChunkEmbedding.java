package org.example.smartreview.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 中文注释：ChunkEmbedding 属于知识库与文档解析模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Data
@TableName("chunk_embedding")
public class ChunkEmbedding {

    private Long id;
    private Long chunkId;
    private String embeddingModel;
    private String embeddingVersion;
    private String vectorStore;
    private String vectorId;
    private Integer dimension;
    private String contentHash;
    private String indexedStatus;
    private OffsetDateTime createdAt;
}
