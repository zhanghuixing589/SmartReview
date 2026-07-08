package org.example.smartreview.module.knowledge.dto;

import java.time.OffsetDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 中文注释：KnowledgeFileUploadResult 属于知识库与文档解析模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class KnowledgeFileUploadResult extends KnowledgeBatchFileSaveItem {

    private OffsetDateTime uploadTime;

    public static KnowledgeFileUploadResult success(
            String fileName,
            String fileExt,
            Long fileSize,
            Long fileId,
            Long knowledgeItemId
    ) {
        KnowledgeFileUploadResult result = new KnowledgeFileUploadResult();
        result.setFileName(fileName);
        result.setFileExt(fileExt);
        result.setFileSize(fileSize);
        result.setFileId(fileId);
        result.setKnowledgeItemId(knowledgeItemId);
        result.setUploadTime(OffsetDateTime.now());
        result.setProgress(100);
        result.setStatus("上传成功");
        result.setMessage("上传成功");
        return result;
    }

    public static KnowledgeFileUploadResult failure(String fileName, String fileExt, String message) {
        KnowledgeFileUploadResult result = new KnowledgeFileUploadResult();
        result.setFileName(fileName);
        result.setFileExt(fileExt);
        result.setUploadTime(OffsetDateTime.now());
        result.setProgress(0);
        result.setStatus("上传失败");
        result.setMessage(message);
        return result;
    }
}
