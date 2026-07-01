package org.example.smartreview.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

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
