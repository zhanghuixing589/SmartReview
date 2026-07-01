package org.example.smartreview.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("document_parse_job")
public class DocumentParseJob {

    private Long id;
    private Long fileId;
    private String parseType;
    private String parserName;
    private String parserVersion;
    private String status;
    private Integer progress;
    private OffsetDateTime startTime;
    private OffsetDateTime endTime;
    private String errorMessage;
    private OffsetDateTime createdAt;
}
