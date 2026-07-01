package org.example.smartreview.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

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
