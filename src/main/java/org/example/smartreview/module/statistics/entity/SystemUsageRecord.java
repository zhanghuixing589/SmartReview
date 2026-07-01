package org.example.smartreview.module.statistics.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("system_usage_record")
public class SystemUsageRecord {

    private Long id;
    private Long userId;
    private String moduleCode;
    private String actionCode;
    private String taskType;
    private String modelName;
    private Integer tokenInput;
    private Integer tokenOutput;
    private BigDecimal costAmount;
    private Boolean successFlag;
    private Long durationMs;
    private OffsetDateTime occurredAt;
}
