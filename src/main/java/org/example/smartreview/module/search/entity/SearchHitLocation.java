package org.example.smartreview.module.search.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("search_hit_location")
public class SearchHitLocation {

    private Long id;
    private Long searchResultId;
    private Long chunkId;
    private Integer pageNo;
    private String locateText;
    private BigDecimal x;
    private BigDecimal y;
    private BigDecimal width;
    private BigDecimal height;
    private BigDecimal score;
}
