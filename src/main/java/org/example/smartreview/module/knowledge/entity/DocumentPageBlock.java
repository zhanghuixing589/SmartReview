package org.example.smartreview.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("document_page_block")
public class DocumentPageBlock {

    private Long id;
    private Long pageId;
    private String blockType;
    private String blockText;
    private String bbox;
    private String polygon;
    private BigDecimal confidence;
    private Integer sortNo;
    private OffsetDateTime createdAt;
}
