package org.example.smartreview.module.search.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import org.example.smartreview.common.mybatis.JsonbStringTypeHandler;

import java.time.OffsetDateTime;

@Data
@TableName(value = "drawing_qa_record", autoResultMap = true)
public class DrawingQaRecord {

    private Long id;
    private Long taskId;
    private Long knowledgeItemId;
    private String question;
    private String answer;
    @TableField(typeHandler = JsonbStringTypeHandler.class)
    private String answerLocations;
    private String errorMessage;
    private String status;
    private Long createdBy;
    private OffsetDateTime createdAt;
}
