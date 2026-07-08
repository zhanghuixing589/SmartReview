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

/**
 * 中文注释：KnowledgeItemController 属于知识库与文档解析模块，对外暴露 HTTP 接口，负责参数接收、登录态读取和服务层调用编排。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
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
        // 中文注释：列表接口只收集筛选条件，实际查询条件组装放在服务层以便导出复用。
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
        // 中文注释：导出接口复用同一套筛选条件，保证导出的 Excel 和列表查询范围一致。
        byte[] bytes = knowledgeItemService.exportItems(knowledgeType, keyword, startDate, endDate);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"knowledge-items.xlsx\"")
                .body(bytes);
    }

    @GetMapping("/{id}")
    public Result<KnowledgeItem> detail(@PathVariable Long id) {
        // 中文注释：详情使用 getRequiredItem，让不存在的条目统一返回业务错误。
        return Result.success(knowledgeItemService.getRequiredItem(id));
    }

    @PostMapping
    public Result<KnowledgeItem> create(@Valid @RequestBody KnowledgeItemRequest request) {
        // 中文注释：创建入口只校验请求体格式，默认状态和实体转换交给服务层。
        return Result.success(knowledgeItemService.createItem(request));
    }

    @PutMapping("/{id}")
    public Result<KnowledgeItem> update(@PathVariable Long id, @Valid @RequestBody KnowledgeItemRequest request) {
        // 中文注释：路径 id 是更新目标，请求体只表达可修改字段，避免前端覆盖主键。
        return Result.success(knowledgeItemService.updateItem(id, request));
    }

    @PostMapping("/{id}/file")
    public Result<FileResource> uploadFile(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        // 中文注释：文件上传必须绑定到已有知识条目，因此路径里保留条目 id。
        return Result.success(knowledgeItemService.uploadItemFile(id, file));
    }

    @PostMapping("/import")
    public Result<KnowledgeImportResult> importItems(@RequestParam("file") MultipartFile file) {
        // 中文注释：Excel 导入返回逐行结果，方便前端展示成功数和失败原因。
        return Result.success(knowledgeItemService.importItems(file));
    }

    @PostMapping("/batch-files")
    public Result<List<KnowledgeFileUploadResult>> batchUploadFiles(
            @RequestParam("knowledgeType") String knowledgeType,
            @RequestParam("files") MultipartFile[] files
    ) {
        // 中文注释：批量上传阶段只保存文件并返回临时结果，用户确认保存后才创建知识条目。
        return Result.success(knowledgeItemService.batchUploadFiles(knowledgeType, files));
    }

    @PostMapping("/batch-files/save")
    public Result<KnowledgeImportResult> saveBatchUploadedFiles(@RequestBody KnowledgeBatchFileSaveRequest request) {
        // 中文注释：保存接口接收前一步上传结果，服务层会只为上传成功的文件创建停用条目。
        return Result.success(knowledgeItemService.saveBatchUploadedFiles(request));
    }

    @GetMapping("/{id}/preview")
    public ResponseEntity<?> preview(@PathVariable Long id) {
        // 中文注释：预览用 inline 响应头，让浏览器直接展示 PDF/图片/文本而不是下载。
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
        // 中文注释：单条下载统一导出 Excel，避免不同原始文件格式导致前端下载行为不一致。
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
        // 中文注释：删除入口委托服务层先校验条目存在，再执行删除。
        return Result.success(knowledgeItemService.removeItem(id));
    }

    private String excelFileName(KnowledgeItem item) {
        // 中文注释：优先用条目标题作为文件名，标题为空时用 ID 兜底保证下载文件可识别。
        String title = item.getTitle() == null || item.getTitle().isBlank() ? "knowledge-item-" + item.getId() : item.getTitle();
        return title + ".xlsx";
    }
}
