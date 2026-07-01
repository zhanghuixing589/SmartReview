package org.example.smartreview.module.search.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("drawing_qa_record")
public class DrawingQaRecord {

    private Long id;
    private Long taskId;
    private Long knowledgeItemId;
    private String question;
    private String answer;
    private String status;
    private Long createdBy;
    private OffsetDateTime createdAt;
}
