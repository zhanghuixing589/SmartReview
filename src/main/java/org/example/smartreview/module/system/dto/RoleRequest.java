package org.example.smartreview.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 中文注释：RoleRequest 属于系统管理与权限模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。
 */
@Data
public class RoleRequest {
    @NotBlank(message = "roleCode is required")
    private String roleCode;

    @NotBlank(message = "roleName is required")
    private String roleName;

    private Integer status;
}
