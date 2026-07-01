package org.example.smartreview.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("document_page")
public class DocumentPage {

    private Long id;
    private Long fileId;
    private Integer pageNo;
    private BigDecimal pageWidth;
    private BigDecimal pageHeight;
    private String imageUrl;
    private String ocrText;
    private BigDecimal ocrConfidence;
    private OffsetDateTime createdAt;
}
