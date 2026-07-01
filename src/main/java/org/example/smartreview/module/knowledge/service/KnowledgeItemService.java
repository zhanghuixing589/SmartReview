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
import org.example.smartreview.common.exception.BizException;
import org.example.smartreview.common.result.ResultCode;
import org.example.smartreview.common.utils.FileUtils;
import org.example.smartreview.common.utils.Md5Utils;
import org.example.smartreview.module.file.entity.FileResource;
import org.example.smartreview.module.file.service.FileResourceService;
import org.example.smartreview.module.knowledge.dto.KnowledgeItemRequest;
import org.example.smartreview.module.knowledge.entity.KnowledgeItem;
import org.example.smartreview.module.knowledge.mapper.KnowledgeItemMapper;
import org.example.smartreview.module.system.dto.PageResult;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class KnowledgeItemService extends ServiceImpl<KnowledgeItemMapper, KnowledgeItem> {

    private final FileResourceService fileResourceService;
    private final Path uploadRoot;

    public KnowledgeItemService(
            FileResourceService fileResourceService,
            @Value("${smart-review.upload.knowledge-path:data/uploads/knowledge}") String uploadPath
    ) {
        this.fileResourceService = fileResourceService;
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

        item.setFileId(resource.getId());
        updateById(item);
        return resource;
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
