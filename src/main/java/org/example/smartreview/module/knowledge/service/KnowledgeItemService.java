package org.example.smartreview.module.knowledge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.example.smartreview.common.exception.BizException;
import org.example.smartreview.common.result.ResultCode;
import org.example.smartreview.common.utils.FileUtils;
import org.example.smartreview.common.utils.Md5Utils;
import org.example.smartreview.infrastructure.parser.FilePreviewImage;
import org.example.smartreview.infrastructure.parser.FilePreviewImageService;
import org.example.smartreview.module.file.entity.FileResource;
import org.example.smartreview.module.file.service.FileResourceService;
import org.example.smartreview.module.knowledge.dto.KnowledgeBatchFileSaveItem;
import org.example.smartreview.module.knowledge.dto.KnowledgeBatchFileSaveRequest;
import org.example.smartreview.module.knowledge.dto.KnowledgeFileUploadResult;
import org.example.smartreview.module.knowledge.dto.KnowledgeImportRow;
import org.example.smartreview.module.knowledge.dto.KnowledgeImportResult;
import org.example.smartreview.module.knowledge.dto.KnowledgeItemRequest;
import org.example.smartreview.module.knowledge.dto.KnowledgePreviewResource;
import org.example.smartreview.module.knowledge.entity.KnowledgeItem;
import org.example.smartreview.module.knowledge.mapper.KnowledgeItemMapper;
import org.example.smartreview.module.system.dto.PageResult;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class KnowledgeItemService extends ServiceImpl<KnowledgeItemMapper, KnowledgeItem> {

    private final FileResourceService fileResourceService;
    private final KnowledgeExcelService knowledgeExcelService;
    private final FilePreviewImageService filePreviewImageService;
    private final Path uploadRoot;
    private static final long MAX_BATCH_FILE_SIZE = 200L * 1024 * 1024;
    private static final int MAX_BATCH_FILE_COUNT = 50;
    private static final Set<String> BATCH_FILE_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "jpg", "png", "dwg"
    );

    public KnowledgeItemService(
            FileResourceService fileResourceService,
            KnowledgeExcelService knowledgeExcelService,
            FilePreviewImageService filePreviewImageService,
            @Value("${smart-review.upload.knowledge-path:data/uploads/knowledge}") String uploadPath
    ) {
        this.fileResourceService = fileResourceService;
        this.knowledgeExcelService = knowledgeExcelService;
        this.filePreviewImageService = filePreviewImageService;
        this.uploadRoot = Path.of(uploadPath).toAbsolutePath().normalize();
    }

    public PageResult<KnowledgeItem> pageItems(
            String knowledgeType,
            String keyword,
            LocalDate startDate,
            LocalDate endDate,
            long pageNo,
            long pageSize
    ) {
        LambdaQueryWrapper<KnowledgeItem> query = new LambdaQueryWrapper<KnowledgeItem>()
                .eq(StringUtils.hasText(knowledgeType), KnowledgeItem::getKnowledgeType, knowledgeType)
                .ge(startDate != null, KnowledgeItem::getPublishDate, startDate)
                .le(endDate != null, KnowledgeItem::getPublishDate, endDate)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(KnowledgeItem::getTitle, keyword)
                        .or()
                        .like(KnowledgeItem::getDrawingCode, keyword)
                        .or()
                        .like(KnowledgeItem::getDrawingName, keyword)
                        .or()
                        .like(KnowledgeItem::getProjectName, keyword)
                        .or()
                        .like(KnowledgeItem::getAuthor, keyword))
                .orderByDesc(KnowledgeItem::getUpdatedAt)
                .orderByDesc(KnowledgeItem::getCreatedAt)
                .orderByDesc(KnowledgeItem::getId);

        Page<KnowledgeItem> page = page(new Page<>(pageNo, pageSize), query);
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    public KnowledgeItem getRequiredItem(Long id) {
        KnowledgeItem item = getById(id);
        if (item == null) {
            throw new BizException(ResultCode.KNOWLEDGE_NOT_FOUND);
        }
        return item;
    }

    public KnowledgeItem createItem(KnowledgeItemRequest request) {
        KnowledgeItem item = toItem(request);
        save(item);
        return item;
    }

    public KnowledgeItem updateItem(Long id, KnowledgeItemRequest request) {
        KnowledgeItem item = getRequiredItem(id);
        BeanUtils.copyProperties(request, item);
        item.setStatus(defaultStatus(request.getStatus()));
        updateById(item);
        return item;
    }

    public boolean removeItem(Long id) {
        getRequiredItem(id);
        return removeById(id);
    }

    @Transactional
    public FileResource uploadItemFile(Long id, MultipartFile file) {
        KnowledgeItem item = getRequiredItem(id);
        FileResource resource = storeFile(file);
        item.setFileId(resource.getId());
        updateById(item);
        return resource;
    }

    public byte[] exportItems(String knowledgeType, String keyword, LocalDate startDate, LocalDate endDate) {
        List<KnowledgeItem> items = list(queryItems(knowledgeType, keyword, startDate, endDate));
        Map<Long, String> fileNames = fileNameMap(items.stream()
                .map(KnowledgeItem::getFileId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        return knowledgeExcelService.exportItems(items, fileNames, previewImageMap(fileNames.keySet()));
    }

    public byte[] downloadItemExcel(Long id) {
        KnowledgeItem item = getRequiredItem(id);
        Map<Long, String> fileNames = fileNameMap(item.getFileId() == null ? Collections.emptySet() : Set.of(item.getFileId()));
        return knowledgeExcelService.exportItems(List.of(item), fileNames, previewImageMap(fileNames.keySet()));
    }

    @Transactional
    public KnowledgeImportResult importItems(MultipartFile file) {
        List<KnowledgeImportRow> rows = knowledgeExcelService.parseImport(file);
        int successCount = 0;
        List<String> messages = new ArrayList<>();
        Set<Long> seenItemIds = new HashSet<>();

        for (KnowledgeImportRow row : rows) {
            if (row.getKnowledgeItemId() == null) {
                messages.add("第" + row.getRowNumber() + "行：知识条目ID不能为空");
                continue;
            }
            if (!seenItemIds.add(row.getKnowledgeItemId())) {
                messages.add("第" + row.getRowNumber() + "行：知识条目ID重复");
                continue;
            }
            KnowledgeItem item = getById(row.getKnowledgeItemId());
            if (item == null) {
                messages.add("第" + row.getRowNumber() + "行：知识条目ID不存在");
                continue;
            }

            KnowledgeItemRequest request = row.getRequest();
            String validationMessage = validateImportRow(row, item, request);
            if (validationMessage != null) {
                messages.add(validationMessage);
                continue;
            }
            applyImportRequest(item, request);
            updateById(item);
            successCount++;
        }

        return KnowledgeImportResult.of(successCount, messages.size(), messages);
    }

    @Transactional
    public List<KnowledgeFileUploadResult> batchUploadFiles(String knowledgeType, MultipartFile[] files) {
        if (!StringUtils.hasText(knowledgeType)) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "knowledgeType is required");
        }
        if (files == null || files.length == 0) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "files are required");
        }
        List<KnowledgeFileUploadResult> results = new ArrayList<>();
        for (int i = 0; i < files.length; i++) {
            MultipartFile file = files[i];
            String originalName = FileUtils.sanitizeFilename(file.getOriginalFilename());
            String fileExt = FileUtils.getExtension(originalName);
            if (i >= MAX_BATCH_FILE_COUNT) {
                results.add(KnowledgeFileUploadResult.failure(originalName, fileExt, "单次最多上传50个文件"));
                continue;
            }
            String validationMessage = validateBatchFile(file, originalName, fileExt);
            if (validationMessage != null) {
                results.add(KnowledgeFileUploadResult.failure(originalName, fileExt, validationMessage));
                continue;
            }
            try {
                FileResource resource = storeFile(file);
                results.add(KnowledgeFileUploadResult.success(
                        resource.getOriginalName(),
                        resource.getFileExt(),
                        resource.getFileSize(),
                        resource.getId(),
                        null
                ));
            } catch (RuntimeException e) {
                results.add(KnowledgeFileUploadResult.failure(originalName, fileExt, e.getMessage()));
            }
        }
        return results;
    }

    private String validateBatchFile(MultipartFile file, String originalName, String fileExt) {
        if (file == null || file.isEmpty()) {
            return "文件不能为空";
        }
        if (!StringUtils.hasText(originalName) || !BATCH_FILE_EXTENSIONS.contains(fileExt.toLowerCase())) {
            return "文件格式不支持";
        }
        if (file.getSize() > MAX_BATCH_FILE_SIZE) {
            return "文件大小超过200MB";
        }
        return null;
    }

    @Transactional
    public KnowledgeImportResult saveBatchUploadedFiles(KnowledgeBatchFileSaveRequest request) {
        if (request == null) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "save request is required");
        }
        return saveBatchUploadedFiles(request.getKnowledgeType(), request.getFiles());
    }

    @Transactional
    public KnowledgeImportResult saveBatchUploadedFiles(String knowledgeType, List<? extends KnowledgeBatchFileSaveItem> files) {
        if (!StringUtils.hasText(knowledgeType)) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "knowledgeType is required");
        }
        if (files == null || files.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "files are required");
        }
        int successCount = 0;
        List<String> messages = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            KnowledgeBatchFileSaveItem file = files.get(i);
            int rowNumber = i + 1;
            if (file == null || !"上传成功".equals(file.getStatus()) || file.getFileId() == null) {
                messages.add("第" + rowNumber + "个文件：未上传成功，未创建知识条目");
                continue;
            }
            try {
                KnowledgeItem item = new KnowledgeItem();
                item.setFileId(file.getFileId());
                item.setKnowledgeType(knowledgeType);
                item.setTitle(defaultTitle(file.getFileName()));
                item.setStatus(0);
                save(item);
                file.setKnowledgeItemId(item.getId());
                successCount++;
            } catch (RuntimeException e) {
                messages.add("第" + rowNumber + "个文件：" + e.getMessage());
            }
        }
        return KnowledgeImportResult.of(successCount, messages.size(), messages);
    }

    public KnowledgePreviewResource previewItemFile(Long id) {
        KnowledgeItem item = getRequiredItem(id);
        if (item.getFileId() == null) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        FileResource resource = fileResourceService.getById(item.getFileId());
        if (resource == null || !StringUtils.hasText(resource.getStorageUrl())) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        String contentType = previewContentType(resource.getOriginalName());
        Path path = uploadRoot.resolve(resource.getStorageUrl()).normalize();
        if (!path.startsWith(uploadRoot) || !Files.exists(path)) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        return KnowledgePreviewResource.of(resource.getOriginalName(), contentType, new FileSystemResource(path));
    }

    private FileResource storeFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "uploaded file is empty");
        }

        String originalName = FileUtils.sanitizeFilename(file.getOriginalFilename());
        if (!StringUtils.hasText(originalName)) {
            originalName = "upload";
        }
        String storedName = FileUtils.generateUniqueFileName(originalName);
        Path target = uploadRoot.resolve(storedName).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new BizException(ResultCode.FILE_UPLOAD_FAILED);
        }

        try {
            Files.createDirectories(uploadRoot);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new BizException(ResultCode.FILE_UPLOAD_FAILED.getCode(), "file storage failed");
        }

        FileResource resource = new FileResource();
        resource.setOriginalName(originalName);
        resource.setFileName(storedName);
        resource.setFileExt(FileUtils.getExtension(originalName));
        resource.setFileSize(file.getSize());
        resource.setStorageUrl(uploadRoot.relativize(target).toString().replace('\\', '/'));
        try (InputStream inputStream = Files.newInputStream(target)) {
            resource.setFileMd5(Md5Utils.md5(inputStream));
        } catch (IOException e) {
            throw new BizException(ResultCode.FILE_UPLOAD_FAILED.getCode(), "file md5 calculation failed");
        }
        resource.setSourceType("knowledge");
        resource.setUploadStatus("completed");
        resource.setUploadProgress(100);
        resource.setParseStatus("pending");
        resource.setDeletedFlag(false);
        fileResourceService.save(resource);
        return resource;
    }

    private LambdaQueryWrapper<KnowledgeItem> queryItems(
            String knowledgeType,
            String keyword,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return new LambdaQueryWrapper<KnowledgeItem>()
                .eq(StringUtils.hasText(knowledgeType), KnowledgeItem::getKnowledgeType, knowledgeType)
                .ge(startDate != null, KnowledgeItem::getPublishDate, startDate)
                .le(endDate != null, KnowledgeItem::getPublishDate, endDate)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(KnowledgeItem::getTitle, keyword)
                        .or()
                        .like(KnowledgeItem::getDrawingCode, keyword)
                        .or()
                        .like(KnowledgeItem::getDrawingName, keyword)
                        .or()
                        .like(KnowledgeItem::getProjectName, keyword)
                        .or()
                        .like(KnowledgeItem::getAuthor, keyword))
                .orderByDesc(KnowledgeItem::getUpdatedAt)
                .orderByDesc(KnowledgeItem::getCreatedAt)
                .orderByDesc(KnowledgeItem::getId);
    }

    private Map<Long, String> fileNameMap(Collection<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return fileResourceService.listByIds(fileIds).stream()
                .collect(Collectors.toMap(FileResource::getId, FileResource::getOriginalName, (left, right) -> left));
    }

    private Map<Long, FilePreviewImage> previewImageMap(Collection<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return fileResourceService.listByIds(fileIds).stream()
                .map(this::renderFilePreview)
                .flatMap(Optional::stream)
                .collect(Collectors.toMap(FilePreviewImage::fileId, Function.identity(), (left, right) -> left));
    }

    private Optional<FilePreviewImage> renderFilePreview(FileResource resource) {
        if (resource == null || resource.getId() == null || !StringUtils.hasText(resource.getStorageUrl())) {
            return Optional.empty();
        }
        Path path = uploadRoot.resolve(resource.getStorageUrl()).normalize();
        if (!path.startsWith(uploadRoot) || !Files.exists(path)) {
            return Optional.empty();
        }
        return filePreviewImageService.renderPreview(resource.getId(), path, resource.getOriginalName());
    }

    private String defaultTitle(String originalName) {
        String name = FileUtils.getNameWithoutExtension(originalName);
        return StringUtils.hasText(name) ? name : originalName;
    }

    private String validateImportRow(KnowledgeImportRow row, KnowledgeItem item, KnowledgeItemRequest request) {
        if (containsChineseOrInvalidKeywords(request.getKeywords())) {
            return "第" + row.getRowNumber() + "行：关键词格式错误";
        }
        if (clearsRequiredField(request)) {
            return "第" + row.getRowNumber() + "行：必填字段不可清空";
        }
        Integer targetStatus = request.getStatus() == null ? item.getStatus() : request.getStatus();
        if (targetStatus != null && targetStatus == 1 && !hasRequiredMetadataAfterImport(item, request)) {
            return "第" + row.getRowNumber() + "行：必填信息未完善，无法启用";
        }
        return null;
    }

    private boolean hasRequiredMetadataAfterImport(KnowledgeItem item, KnowledgeItemRequest request) {
        return StringUtils.hasText(nextValue(item.getKnowledgeType(), request.getKnowledgeType()))
                && StringUtils.hasText(nextValue(item.getTitle(), request.getTitle()))
                && StringUtils.hasText(nextValue(item.getDrawingCode(), request.getDrawingCode()))
                && StringUtils.hasText(nextValue(item.getVersion(), request.getVersion()))
                && StringUtils.hasText(nextValue(item.getKeywords(), request.getKeywords()));
    }

    private boolean clearsRequiredField(KnowledgeItemRequest request) {
        return isClear(request.getKnowledgeType())
                || isClear(request.getTitle())
                || isClear(request.getDrawingCode())
                || isClear(request.getVersion())
                || isClear(request.getKeywords());
    }

    private String nextValue(String currentValue, String importedValue) {
        if (!StringUtils.hasText(importedValue)) {
            return currentValue;
        }
        return isClear(importedValue) ? null : importedValue;
    }

    private boolean containsChineseOrInvalidKeywords(String keywords) {
        if (!StringUtils.hasText(keywords)) {
            return false;
        }
        if (isClear(keywords)) {
            return false;
        }
        String[] parts = keywords.split(",", -1);
        for (String part : parts) {
            String keyword = part.trim();
            if (!StringUtils.hasText(keyword) || !keyword.matches("[A-Za-z0-9 _-]+")) {
                return true;
            }
        }
        return false;
    }

    private void applyImportRequest(KnowledgeItem item, KnowledgeItemRequest request) {
        applyString(request.getKnowledgeType(), item::setKnowledgeType);
        applyString(request.getTitle(), item::setTitle);
        applyString(request.getDrawingCode(), item::setDrawingCode);
        applyString(request.getDrawingName(), item::setDrawingName);
        applyString(request.getProjectName(), item::setProjectName);
        applyString(request.getContractNo(), item::setContractNo);
        applyString(request.getVersion(), item::setVersion);
        if (request.getPublishDate() != null) {
            item.setPublishDate(request.getPublishDate());
        }
        applyString(request.getProfessionalCode(), item::setProfessionalCode);
        applyString(request.getDisciplineName(), item::setDisciplineName);
        applyString(request.getSystemCode(), item::setSystemCode);
        applyString(request.getSystemSource(), item::setSystemSource);
        applyString(request.getAuthor(), item::setAuthor);
        applyString(request.getKeywords(), item::setKeywords);
        applyString(request.getSummary(), item::setSummary);
        applyString(request.getEffectiveStatus(), item::setEffectiveStatus);
        if (request.getEffectiveDate() != null) {
            item.setEffectiveDate(request.getEffectiveDate());
        }
        if (request.getExpireDate() != null) {
            item.setExpireDate(request.getExpireDate());
        }
        applyString(request.getReviewStatus(), item::setReviewStatus);
        if (request.getStatus() != null) {
            item.setStatus(request.getStatus());
        }
    }

    private void applyString(String importedValue, java.util.function.Consumer<String> setter) {
        if (!StringUtils.hasText(importedValue)) {
            return;
        }
        setter.accept(isClear(importedValue) ? null : importedValue);
    }

    private boolean isClear(String value) {
        return "<CLEAR>".equals(value);
    }

    private String previewContentType(String fileName) {
        String ext = FileUtils.getExtension(fileName).toLowerCase();
        if ("pdf".equals(ext)) {
            return "application/pdf";
        }
        if (FileUtils.isImage(fileName)) {
            return switch (ext) {
                case "jpg", "jpeg" -> "image/jpeg";
                case "gif" -> "image/gif";
                case "bmp" -> "image/bmp";
                case "webp" -> "image/webp";
                case "svg" -> "image/svg+xml";
                default -> "image/png";
            };
        }
        if (FileUtils.isText(fileName)) {
            return "text/plain;charset=UTF-8";
        }
        throw new BizException(ResultCode.BAD_REQUEST.getCode(), "暂不支持该文件格式在线预览");
    }

    private KnowledgeItem toItem(KnowledgeItemRequest request) {
        KnowledgeItem item = new KnowledgeItem();
        BeanUtils.copyProperties(request, item);
        item.setStatus(defaultStatus(request.getStatus()));
        return item;
    }

    private Integer defaultStatus(Integer status) {
        return status == null ? 1 : status;
    }
}
