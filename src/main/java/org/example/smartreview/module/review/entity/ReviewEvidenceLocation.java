package org.example.smartreview.module.review.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 中文注释：ReviewEvidenceLocation 属于文档智能审查模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。
 */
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
