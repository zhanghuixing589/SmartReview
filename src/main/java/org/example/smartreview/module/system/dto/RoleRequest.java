package org.example.smartreview.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RoleRequest {
    @NotBlank(message = "roleCode is required")
    private String roleCode;

    @NotBlank(message = "roleName is required")
    private String roleName;

    private Integer status;
}
