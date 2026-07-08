package org.example.smartreview.module.review.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 中文注释：DocReviewTask 属于文档智能审查模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。
 */
@Data
@TableName("doc_review_task")
public class DocReviewTask {

    private Long id;
    private Long taskId;
    private String reviewType;
    private Long basisFileId;
    private Integer totalCount;
    private Integer finishedCount;
    private Integer passedCount;
    private Integer failedCount;
    private Integer warningCount;
    private BigDecimal accuracyRate;
    private Long reportFileId;
    private OffsetDateTime createdAt;
}
