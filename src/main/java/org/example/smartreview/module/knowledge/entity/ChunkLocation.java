package org.example.smartreview.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 中文注释：ChunkLocation 属于知识库与文档解析模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Data
@TableName("chunk_location")
public class ChunkLocation {

    private Long id;
    private Long chunkId;
    private Integer pageNo;
    private BigDecimal x;
    private BigDecimal y;
    private BigDecimal width;
    private BigDecimal height;
    private String locateText;
    private String coordinateSystem;
    private BigDecimal pageWidth;
    private BigDecimal pageHeight;
    private String polygon;
    private String bboxSource;
}
