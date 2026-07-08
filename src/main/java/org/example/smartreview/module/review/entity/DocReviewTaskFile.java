package org.example.smartreview.module.review.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 中文注释：DocReviewTaskFile 属于文档智能审查模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。
 */
@Data
@TableName("doc_review_task_file")
public class DocReviewTaskFile {

    private Long id;
    private Long reviewTaskId;
    private Long reviewFileId;
    private String reviewStatus;
    private OffsetDateTime createdAt;
}
