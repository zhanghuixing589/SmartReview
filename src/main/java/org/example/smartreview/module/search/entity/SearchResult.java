package org.example.smartreview.module.search.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("search_result")
public class SearchResult {

    private Long id;
    private Long taskId;
    private Long knowledgeItemId;
    private BigDecimal relevanceScore;
    private Integer rankNo;
    private OffsetDateTime createdAt;
}
