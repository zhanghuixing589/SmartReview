package org.example.smartreview.module.review.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("doc_review_issue")
public class DocReviewIssue {

    private Long id;
    private Long reviewTaskId;
    private Long reviewFileId;
    private String issueType;
    private String issueSubType;
    private String issueLevel;
    private String issueDesc;
    private Integer locatePage;
    private String locateText;
    private String locateBbox;
    private String ruleCode;
    private String ruleContent;
    private Long ruleId;
    private String ruleVersion;
    private Long basisFileId;
    private Integer basisPage;
    private String basisBbox;
    private BigDecimal confidenceScore;
    private String confirmStatus;
    private String suggestion;
    private OffsetDateTime detectedAt;
}
