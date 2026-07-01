package org.example.smartreview.module.file.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("file_resource")
public class FileResource {

    private Long id;
    private String originalName;
    private String fileName;
    private String fileExt;
    private Long fileSize;
    private String storageUrl;
    private String fileMd5;
    private String sourceType;
    private String securityLevel;
    private String versionNo;
    private Long parentFileId;
    private String uploadStatus;
    private Integer uploadProgress;
    private String parseStatus;
    private String failReason;
    private Long uploadedBy;
    private Boolean deletedFlag;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
