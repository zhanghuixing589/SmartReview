package org.example.smartreview.module.review.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("review_rule_version")
public class ReviewRuleVersion {

    private Long id;
    private Long ruleId;
    private String ruleVersion;
    private String ruleContent;
    private String ruleExpression;
    private String promptTemplate;
    private String effectiveStatus;
    private OffsetDateTime effectiveAt;
    private Long createdBy;
    private OffsetDateTime createdAt;
}
