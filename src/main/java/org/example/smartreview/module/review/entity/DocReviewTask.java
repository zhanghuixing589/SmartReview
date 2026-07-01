package org.example.smartreview.module.review.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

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
