package org.example.smartreview.module.review.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 中文注释：ReviewRule 属于文档智能审查模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。
 */
@Data
@TableName("review_rule")
public class ReviewRule {

    private Long id;
    private String ruleCode;
    private String ruleName;
    private String ruleType;
    private String ruleContent;
    private String severity;
    private Boolean enabled;
    private String ruleVersion;
    private String ruleSource;
    private String ruleScope;
    private String ruleExpression;
    private Long promptTemplateId;
    private String effectiveStatus;
    private Long createdBy;
    private OffsetDateTime createdAt;
}
