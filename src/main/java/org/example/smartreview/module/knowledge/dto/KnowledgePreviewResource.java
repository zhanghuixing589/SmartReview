package org.example.smartreview.module.knowledge.dto;

import lombok.Data;
import org.springframework.core.io.Resource;

@Data
public class KnowledgePreviewResource {

    private String fileName;
    private String contentType;
    private Resource resource;

    public static KnowledgePreviewResource of(String fileName, String contentType, Resource resource) {
        KnowledgePreviewResource preview = new KnowledgePreviewResource();
        preview.setFileName(fileName);
        preview.setContentType(contentType);
        preview.setResource(resource);
        return preview;
    }
}
