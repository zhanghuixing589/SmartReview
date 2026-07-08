package org.example.smartreview.module.system.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 中文注释：LoginResponse 属于系统管理与权限模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private Long userId;
    private String username;
    private String realName;
    private String roleCode;
}
