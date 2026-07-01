package org.example.smartreview.module.search.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("search_history")
public class SearchHistory {

    private Long id;
    private Long userId;
    private Long taskId;
    private String queryText;
    private String searchType;
    private Integer resultCount;
    private OffsetDateTime createdAt;
}
