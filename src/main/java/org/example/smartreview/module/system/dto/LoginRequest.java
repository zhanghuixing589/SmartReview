package org.example.smartreview.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 中文注释：LoginRequest 属于系统管理与权限模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。
 */
@Data
public class LoginRequest {
    @NotBlank(message = "username is required")
    private String username;

    @NotBlank(message = "password is required")
    private String password;
}
