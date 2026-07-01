package org.example.smartreview.module.review.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("doc_review_task_file")
public class DocReviewTaskFile {

    private Long id;
    private Long reviewTaskId;
    private Long reviewFileId;
    private String reviewStatus;
    private OffsetDateTime createdAt;
}
