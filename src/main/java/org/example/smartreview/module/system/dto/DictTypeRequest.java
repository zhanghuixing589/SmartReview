package org.example.smartreview.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DictTypeRequest {
    private Long parentId;

    @NotBlank(message = "dictCode is required")
    private String dictCode;

    @NotBlank(message = "dictName is required")
    private String dictName;

    private Integer status;
    private String remark;
}
