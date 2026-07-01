package org.example.smartreview.module.review.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("review_evidence_location")
public class ReviewEvidenceLocation {

    private Long id;
    private Long issueId;
    private Long fileId;
    private String evidenceRole;
    private Integer pageNo;
    private String locateText;
    private String bbox;
    private BigDecimal confidenceScore;
    private OffsetDateTime createdAt;
}
