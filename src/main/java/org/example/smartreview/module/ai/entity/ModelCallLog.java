package org.example.smartreview.module.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("model_call_log")
public class ModelCallLog {

    private Long id;
    private Long taskId;
    private String callType;
    private String provider;
    private String modelName;
    private String promptVersion;
    private Integer inputTokens;
    private Integer outputTokens;
    private Long latencyMs;
    private Boolean successFlag;
    private String errorMessage;
    private OffsetDateTime createdAt;
}
