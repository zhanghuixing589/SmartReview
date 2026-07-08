package org.example.smartreview.module.review.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 中文注释：ReviewRuleVersion 属于文档智能审查模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。
 */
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
