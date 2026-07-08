package org.example.smartreview.module.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 中文注释：SysOperationLog 属于系统管理与权限模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。
 */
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
