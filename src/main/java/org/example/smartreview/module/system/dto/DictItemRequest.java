package org.example.smartreview.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 中文注释：DictItemRequest 属于系统管理与权限模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。
 */
@Data
public class DictItemRequest {
    @NotNull(message = "dictTypeId is required")
    private Long dictTypeId;

    @NotBlank(message = "itemCode is required")
    private String itemCode;

    @NotBlank(message = "itemName is required")
    private String itemName;

    private String itemValue;
    private Integer sortNo;
    private Integer status;
    private String remark;
}
