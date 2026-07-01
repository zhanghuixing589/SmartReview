package org.example.smartreview.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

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
