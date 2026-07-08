package org.example.smartreview.module.statistics.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 中文注释：SystemUsageRecord 属于统计分析模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。
 */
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
