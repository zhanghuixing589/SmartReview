package org.example.smartreview.module.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("ai_task")
public class AiTask {

    private Long id;
    private String taskNo;
    private String taskType;
    private Long userId;
    private String inputText;
    private String status;
    private Integer progress;
    private Boolean cancelFlag;
    private String callbackUrl;
    private String modelProvider;
    private String modelName;
    private String promptVersion;
    private Integer retryCount;
    private Integer tokenUsage;
    private OffsetDateTime startTime;
    private OffsetDateTime endTime;
    private Long durationMs;
    private String errorMessage;
    private OffsetDateTime createdAt;
}
