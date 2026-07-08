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

/**
 * 中文注释：KnowledgeItemService 属于知识库与文档解析模块，承载业务流程，负责领域校验、数据组装以及跨 Mapper 或外部服务的编排。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Service
public class KnowledgeItemService extends ServiceImpl<KnowledgeItemMapper, KnowledgeItem> {

    private final FileResourceService fileResourceService;
    private final KnowledgeExcelService knowledgeExcelService;
    private final FilePreviewImageService filePreviewImageService;
    private final Path uploadRoot;
    // 中文注释：批量上传限制单文件 200MB，是为了防止一次请求占满本地磁盘和 JVM IO 资源。
    private static final long MAX_BATCH_FILE_SIZE = 200L * 1024 * 1024;
    // 中文注释：单次最多 50 个文件，原因是批量接口需要逐个落盘并返回每个文件状态。
    private static final int MAX_BATCH_FILE_COUNT = 50;
    // 中文注释：这里列出的格式是业务允许入库的知识文件类型，预览能力会在后续再按格式细分。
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
        // 中文注释：上传根路径统一转绝对路径，后面拼接文件名时才能可靠防止路径穿越。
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
        // 中文注释：知识库列表按类型、关键字和发布日期筛选，服务于前端统一查询和导出复用同一套条件。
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
        // 中文注释：知识条目不存在时统一抛业务错误，避免调用方继续绑定文件或导出空数据。
        KnowledgeItem item = getById(id);
        if (item == null) {
            throw new BizException(ResultCode.KNOWLEDGE_NOT_FOUND);
        }
        return item;
    }

    public KnowledgeItem createItem(KnowledgeItemRequest request) {
        // 中文注释：创建条目统一走 toItem，是为了集中处理状态默认值。
        KnowledgeItem item = toItem(request);
        save(item);
        return item;
    }

    public KnowledgeItem updateItem(Long id, KnowledgeItemRequest request) {
        // 中文注释：更新前先读取原条目，原因是只允许修改已存在的知识条目。
        KnowledgeItem item = getRequiredItem(id);
        BeanUtils.copyProperties(request, item);
        item.setStatus(defaultStatus(request.getStatus()));
        updateById(item);
        return item;
    }

    public boolean removeItem(Long id) {
        // 中文注释：删除前先确认存在，避免重复删除时前端误以为删除成功。
        getRequiredItem(id);
        return removeById(id);
    }

    @Transactional
    public FileResource uploadItemFile(Long id, MultipartFile file) {
        // 中文注释：先确认知识条目存在，再保存文件，避免产生无法关联的文件资源。
        KnowledgeItem item = getRequiredItem(id);
        // 中文注释：storeFile 负责落盘和 file_resource 入库，业务层只关心绑定 fileId。
        FileResource resource = storeFile(file);
        item.setFileId(resource.getId());
        updateById(item);
        return resource;
    }

    public byte[] exportItems(String knowledgeType, String keyword, LocalDate startDate, LocalDate endDate) {
        // 中文注释：导出复用列表查询条件，保证用户看到什么范围就能导出什么范围。
        List<KnowledgeItem> items = list(queryItems(knowledgeType, keyword, startDate, endDate));
        // 中文注释：先批量构建 fileId 到文件名的映射，避免导出每行都查一次文件表。
        Map<Long, String> fileNames = fileNameMap(items.stream()
                .map(KnowledgeItem::getFileId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        return knowledgeExcelService.exportItems(items, fileNames, previewImageMap(fileNames.keySet()));
    }

    public byte[] downloadItemExcel(Long id) {
        // 中文注释：单条下载也走 Excel 导出，是为了让下载格式和列表导出保持一致。
        KnowledgeItem item = getRequiredItem(id);
        Map<Long, String> fileNames = fileNameMap(item.getFileId() == null ? Collections.emptySet() : Set.of(item.getFileId()));
        return knowledgeExcelService.exportItems(List.of(item), fileNames, previewImageMap(fileNames.keySet()));
    }

    @Transactional
    public KnowledgeImportResult importItems(MultipartFile file) {
        // 中文注释：Excel 解析只负责把行转成 DTO，业务校验和写库在这里逐行处理。
        List<KnowledgeImportRow> rows = knowledgeExcelService.parseImport(file);
        int successCount = 0;
        List<String> messages = new ArrayList<>();
        Set<Long> seenItemIds = new HashSet<>();

        for (KnowledgeImportRow row : rows) {
            // 中文注释：导入必须携带知识条目 ID，因为当前设计只允许更新已有条目，不自动新建完整元数据。
            if (row.getKnowledgeItemId() == null) {
                messages.add("第" + row.getRowNumber() + "行：知识条目ID不能为空");
                continue;
            }
            // 中文注释：同一个 Excel 里重复更新同一条记录会导致后写覆盖先写，因此直接标记失败。
            if (!seenItemIds.add(row.getKnowledgeItemId())) {
                messages.add("第" + row.getRowNumber() + "行：知识条目ID重复");
                continue;
            }
            // 中文注释：按 ID 读取原条目，是为了把 Excel 中的空单元格解释为“不更新原值”。
            KnowledgeItem item = getById(row.getKnowledgeItemId());
            if (item == null) {
                messages.add("第" + row.getRowNumber() + "行：知识条目ID不存在");
                continue;
            }

            KnowledgeItemRequest request = row.getRequest();
            // 中文注释：导入行先校验再写库，避免半合法数据破坏知识库元数据完整性。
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
            // 中文注释：文件名先做清洗，避免浏览器上传路径或特殊字符影响本地存储。
            String originalName = FileUtils.sanitizeFilename(file.getOriginalFilename());
            String fileExt = FileUtils.getExtension(originalName);
            if (i >= MAX_BATCH_FILE_COUNT) {
                results.add(KnowledgeFileUploadResult.failure(originalName, fileExt, "单次最多上传50个文件"));
                continue;
            }
            // 中文注释：格式或大小不合规时不调用 storeFile，避免无效文件进入 file_resource。
            String validationMessage = validateBatchFile(file, originalName, fileExt);
            if (validationMessage != null) {
                results.add(KnowledgeFileUploadResult.failure(originalName, fileExt, validationMessage));
                continue;
            }
            try {
                // 中文注释：批量上传阶段只保存文件资源，是否创建知识条目交给 saveBatchUploadedFiles 决定。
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
        // 中文注释：请求对象只负责承载参数，实际保存逻辑委托给重载方法，方便测试和复用。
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
            // 中文注释：只有上传成功且有 fileId 的文件才能生成知识条目，失败文件只进入结果消息。
            if (file == null || !"上传成功".equals(file.getStatus()) || file.getFileId() == null) {
                messages.add("第" + rowNumber + "个文件：未上传成功，未创建知识条目");
                continue;
            }
            try {
                // 中文注释：批量文件保存时先创建停用条目，等待用户后续补全元数据后再启用。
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
        // 中文注释：预览必须从知识条目出发，保证用户预览的是业务条目绑定的文件而不是任意磁盘文件。
        KnowledgeItem item = getRequiredItem(id);
        if (item.getFileId() == null) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        FileResource resource = fileResourceService.getById(item.getFileId());
        if (resource == null || !StringUtils.hasText(resource.getStorageUrl())) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        // 中文注释：先判断可预览类型，避免把 Office/DWG 等暂不支持格式直接返回给浏览器。
        String contentType = previewContentType(resource.getOriginalName());
        Path path = uploadRoot.resolve(resource.getStorageUrl()).normalize();
        // 中文注释：startsWith(uploadRoot) 是路径穿越保护，防止 storageUrl 被构造成目录外路径。
        if (!path.startsWith(uploadRoot) || !Files.exists(path)) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        return KnowledgePreviewResource.of(resource.getOriginalName(), contentType, new FileSystemResource(path));
    }

    private FileResource storeFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            // 中文注释：空文件不能落盘，否则后续 MD5、预览和解析状态都没有意义。
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "uploaded file is empty");
        }

        // 中文注释：原始文件名先清洗，避免路径分隔符或非法字符影响本地文件系统。
        String originalName = FileUtils.sanitizeFilename(file.getOriginalFilename());
        if (!StringUtils.hasText(originalName)) {
            originalName = "upload";
        }
        // 中文注释：存储文件名使用唯一名称，避免同名上传互相覆盖。
        String storedName = FileUtils.generateUniqueFileName(originalName);
        Path target = uploadRoot.resolve(storedName).normalize();
        // 中文注释：再次校验目标路径位于上传根目录内，防止恶意文件名造成路径穿越。
        if (!target.startsWith(uploadRoot)) {
            throw new BizException(ResultCode.FILE_UPLOAD_FAILED);
        }

        try {
            // 中文注释：先创建上传目录，再复制文件，保证本地开发环境首次上传也能成功。
            Files.createDirectories(uploadRoot);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new BizException(ResultCode.FILE_UPLOAD_FAILED.getCode(), "file storage failed");
        }

        FileResource resource = new FileResource();
        // 中文注释：file_resource 记录原名、存储名、大小、MD5 和状态，后续预览/解析/下载都依赖这些元数据。
        resource.setOriginalName(originalName);
        resource.setFileName(storedName);
        resource.setFileExt(FileUtils.getExtension(originalName));
        resource.setFileSize(file.getSize());
        resource.setStorageUrl(uploadRoot.relativize(target).toString().replace('\\', '/'));
        try (InputStream inputStream = Files.newInputStream(target)) {
            // 中文注释：保存 MD5 是为了后续做重复文件识别或完整性校验。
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
        // 中文注释：导出和列表共用这套查询条件，避免两个入口筛选结果不一致。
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
        // 中文注释：批量查询文件名，避免导出 Excel 时对每个知识条目单独访问数据库。
        return fileResourceService.listByIds(fileIds).stream()
                .collect(Collectors.toMap(FileResource::getId, FileResource::getOriginalName, (left, right) -> left));
    }

    private Map<Long, FilePreviewImage> previewImageMap(Collection<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) {
            return Collections.emptyMap();
        }
        // 中文注释：预览图按 fileId 建映射，Excel 写行时可以 O(1) 找到对应图片。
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
        // 中文注释：导出预览同样做路径边界校验，避免坏数据把导出流程带到上传目录之外。
        if (!path.startsWith(uploadRoot) || !Files.exists(path)) {
            return Optional.empty();
        }
        return filePreviewImageService.renderPreview(resource.getId(), path, resource.getOriginalName());
    }

    private String defaultTitle(String originalName) {
        // 中文注释：批量导入文件默认用去扩展名的文件名作为标题，方便用户后续在 Excel 中补全元数据。
        String name = FileUtils.getNameWithoutExtension(originalName);
        return StringUtils.hasText(name) ? name : originalName;
    }

    private String validateImportRow(KnowledgeImportRow row, KnowledgeItem item, KnowledgeItemRequest request) {
        // 中文注释：关键字限制为英文、数字、空格、横线和下划线，是为了后续检索分词规则稳定。
        if (containsChineseOrInvalidKeywords(request.getKeywords())) {
            return "第" + row.getRowNumber() + "行：关键词格式错误";
        }
        // 中文注释：必填字段不允许用 <CLEAR> 清空，否则条目会变成不可启用的半成品。
        if (clearsRequiredField(request)) {
            return "第" + row.getRowNumber() + "行：必填字段不可清空";
        }
        Integer targetStatus = request.getStatus() == null ? item.getStatus() : request.getStatus();
        // 中文注释：导入后如果目标状态是启用，就必须保证必填元数据完整。
        if (targetStatus != null && targetStatus == 1 && !hasRequiredMetadataAfterImport(item, request)) {
            return "第" + row.getRowNumber() + "行：必填信息未完善，无法启用";
        }
        return null;
    }

    private boolean hasRequiredMetadataAfterImport(KnowledgeItem item, KnowledgeItemRequest request) {
        // 中文注释：这里用导入后的最终值判断必填项，而不是只看 Excel 本次填写的值。
        return StringUtils.hasText(nextValue(item.getKnowledgeType(), request.getKnowledgeType()))
                && StringUtils.hasText(nextValue(item.getTitle(), request.getTitle()))
                && StringUtils.hasText(nextValue(item.getDrawingCode(), request.getDrawingCode()))
                && StringUtils.hasText(nextValue(item.getVersion(), request.getVersion()))
                && StringUtils.hasText(nextValue(item.getKeywords(), request.getKeywords()));
    }

    private boolean clearsRequiredField(KnowledgeItemRequest request) {
        // 中文注释：<CLEAR> 可以清空可选字段，但不能清空业务必填字段。
        return isClear(request.getKnowledgeType())
                || isClear(request.getTitle())
                || isClear(request.getDrawingCode())
                || isClear(request.getVersion())
                || isClear(request.getKeywords());
    }

    private String nextValue(String currentValue, String importedValue) {
        if (!StringUtils.hasText(importedValue)) {
            // 中文注释：空单元格表示“不更新”，因此沿用数据库当前值。
            return currentValue;
        }
        // 中文注释：<CLEAR> 是显式清空标记，和空单元格的“不更新”语义区分开。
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
        // 中文注释：导入只应用 Excel 中实际填写或显式 <CLEAR> 的字段，空字段不覆盖数据库原值。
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
            // 中文注释：空字符串表示跳过该字段，避免 Excel 空格覆盖原数据。
            return;
        }
        // 中文注释：<CLEAR> 转成 null，其它值按原文本写入。
        setter.accept(isClear(importedValue) ? null : importedValue);
    }

    private boolean isClear(String value) {
        // 中文注释：统一用 <CLEAR> 表示清空字段，避免用户用空单元格时误删数据。
        return "<CLEAR>".equals(value);
    }

    private String previewContentType(String fileName) {
        // 中文注释：预览前根据扩展名决定 Content-Type，浏览器才能用正确方式渲染文件。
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
        // 中文注释：不支持的格式直接拒绝在线预览，避免浏览器下载或错误解析二进制文件。
        throw new BizException(ResultCode.BAD_REQUEST.getCode(), "暂不支持该文件格式在线预览");
    }

    private KnowledgeItem toItem(KnowledgeItemRequest request) {
        // 中文注释：请求 DTO 转实体时统一处理默认状态，避免控制器参与业务默认值判断。
        KnowledgeItem item = new KnowledgeItem();
        BeanUtils.copyProperties(request, item);
        item.setStatus(defaultStatus(request.getStatus()));
        return item;
    }

    private Integer defaultStatus(Integer status) {
        // 中文注释：知识条目默认启用，批量文件导入的草稿条目会在保存逻辑里显式设为停用。
        return status == null ? 1 : status;
    }
}
