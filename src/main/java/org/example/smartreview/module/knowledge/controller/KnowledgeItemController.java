package org.example.smartreview.module.knowledge.controller;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.result.Result;
import org.example.smartreview.module.file.entity.FileResource;
import org.example.smartreview.module.knowledge.dto.KnowledgeBatchFileSaveRequest;
import org.example.smartreview.module.knowledge.dto.KnowledgeFileUploadResult;
import org.example.smartreview.module.knowledge.dto.KnowledgeImportResult;
import org.example.smartreview.module.knowledge.dto.KnowledgeItemRequest;
import org.example.smartreview.module.knowledge.dto.KnowledgePreviewResource;
import org.example.smartreview.module.knowledge.entity.KnowledgeItem;
import org.example.smartreview.module.knowledge.service.KnowledgeItemService;
import org.example.smartreview.module.system.dto.PageResult;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String knowledgeType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        byte[] bytes = knowledgeItemService.exportItems(knowledgeType, keyword, startDate, endDate);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"knowledge-items.xlsx\"")
                .body(bytes);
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

    @PostMapping("/import")
    public Result<KnowledgeImportResult> importItems(@RequestParam("file") MultipartFile file) {
        return Result.success(knowledgeItemService.importItems(file));
    }

    @PostMapping("/batch-files")
    public Result<List<KnowledgeFileUploadResult>> batchUploadFiles(
            @RequestParam("knowledgeType") String knowledgeType,
            @RequestParam("files") MultipartFile[] files
    ) {
        return Result.success(knowledgeItemService.batchUploadFiles(knowledgeType, files));
    }

    @PostMapping("/batch-files/save")
    public Result<KnowledgeImportResult> saveBatchUploadedFiles(@RequestBody KnowledgeBatchFileSaveRequest request) {
        return Result.success(knowledgeItemService.saveBatchUploadedFiles(request));
    }

    @GetMapping("/{id}/preview")
    public ResponseEntity<?> preview(@PathVariable Long id) {
        KnowledgePreviewResource preview = knowledgeItemService.previewItemFile(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(preview.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(preview.getFileName(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(preview.getResource());
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        KnowledgeItem item = knowledgeItemService.getRequiredItem(id);
        byte[] bytes = knowledgeItemService.downloadItemExcel(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(excelFileName(item), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(bytes);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(knowledgeItemService.removeItem(id));
    }

    private String excelFileName(KnowledgeItem item) {
        String title = item.getTitle() == null || item.getTitle().isBlank() ? "knowledge-item-" + item.getId() : item.getTitle();
        return title + ".xlsx";
    }
}
