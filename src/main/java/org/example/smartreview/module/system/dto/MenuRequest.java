package org.example.smartreview.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 中文注释：MenuRequest 属于系统管理与权限模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。
 */
@Data
public class MenuRequest {
    private Long parentId;

    @NotBlank(message = "menuCode is required")
    private String menuCode;

    @NotBlank(message = "menuName is required")
    private String menuName;

    private String permissionCode;
    private Integer sortNo;
}
