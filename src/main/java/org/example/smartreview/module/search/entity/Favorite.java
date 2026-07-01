package org.example.smartreview.module.search.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("favorite")
public class Favorite {

    private Long id;
    private Long userId;
    private String targetType;
    private Long targetId;
    private OffsetDateTime createdAt;
}
