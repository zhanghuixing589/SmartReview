package org.example.smartreview.module.knowledge.controller;

import jakarta.validation.Valid;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.result.Result;
import org.example.smartreview.module.file.entity.FileResource;
import org.example.smartreview.module.knowledge.dto.KnowledgeItemRequest;
import org.example.smartreview.module.knowledge.entity.KnowledgeItem;
import org.example.smartreview.module.knowledge.service.KnowledgeItemService;
import org.example.smartreview.module.system.dto.PageResult;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/knowledge/items")
@RequiredArgsConstructor
public class KnowledgeItemController {

    private final KnowledgeItemService knowledgeItemService;

    @GetMapping
    public Result<PageResult<KnowledgeItem>> list(
            @RequestParam(required = false) String knowledgeType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize
    ) {
        return Result.success(knowledgeItemService.pageItems(
                knowledgeType,
                keyword,
                startDate,
                endDate,
                pageNo,
                pageSize
        ));
    }

    @GetMapping("/{id}")
    public Result<KnowledgeItem> detail(@PathVariable Long id) {
        return Result.success(knowledgeItemService.getRequiredItem(id));
    }

    @PostMapping
    public Result<KnowledgeItem> create(@Valid @RequestBody KnowledgeItemRequest request) {
        return Result.success(knowledgeItemService.createItem(request));
    }

    @PutMapping("/{id}")
    public Result<KnowledgeItem> update(@PathVariable Long id, @Valid @RequestBody KnowledgeItemRequest request) {
        return Result.success(knowledgeItemService.updateItem(id, request));
    }

    @PostMapping("/{id}/file")
    public Result<FileResource> uploadFile(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return Result.success(knowledgeItemService.uploadItemFile(id, file));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(knowledgeItemService.removeItem(id));
    }
}
