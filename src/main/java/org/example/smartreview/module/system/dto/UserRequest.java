package org.example.smartreview.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 中文注释：UserRequest 属于系统管理与权限模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。
 */
@Data
public class UserRequest {
    @NotBlank(message = "username is required")
    private String username;
    private String password;
    private String realName;
    private String roleCode;
    private Integer status;
}
