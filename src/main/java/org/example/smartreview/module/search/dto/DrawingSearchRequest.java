package org.example.smartreview.module.search.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DrawingSearchRequest {

    @NotBlank(message = "queryText is required")
    @Size(max = 1000, message = "queryText is too long")
    private String queryText;
}
