package org.example.smartreview.module.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("sys_operation_log")
public class SysOperationLog {

    private Long id;
    private String requestId;
    private Long userId;
    private String moduleCode;
    private String operationType;
    private String operationDesc;
    private String ip;
    private String userAgent;
    private String beforeData;
    private String afterData;
    private Boolean successFlag;
    private String errorMessage;
    private OffsetDateTime createdAt;
}
