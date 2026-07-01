package org.example.smartreview.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserRequest {
    @NotBlank(message = "username is required")
    private String username;
    private String password;
    private String realName;
    private String roleCode;
    private Integer status;
}
