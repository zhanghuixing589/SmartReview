package org.example.smartreview.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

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
