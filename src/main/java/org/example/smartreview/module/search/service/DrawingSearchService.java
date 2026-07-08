package org.example.smartreview.module.search.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.example.smartreview.common.exception.BizException;
import org.example.smartreview.common.result.ResultCode;
import org.example.smartreview.module.ai.mapper.dto.AiReferenceLocation;
import org.example.smartreview.module.ai.mapper.dto.DeepSeekQaResult;
import org.example.smartreview.module.ai.entity.AiTask;
import org.example.smartreview.module.ai.mapper.AiTaskMapper;
import org.example.smartreview.module.ai.service.DeepSeekClient;
import org.example.smartreview.module.file.entity.FileResource;
import org.example.smartreview.module.file.service.FileResourceService;
import org.example.smartreview.module.knowledge.dto.KnowledgePreviewResource;
import org.example.smartreview.module.knowledge.entity.ChunkLocation;
import org.example.smartreview.module.knowledge.entity.KnowledgeChunk;
import org.example.smartreview.module.knowledge.entity.KnowledgeItem;
import org.example.smartreview.module.knowledge.mapper.ChunkLocationMapper;
import org.example.smartreview.module.knowledge.mapper.KnowledgeChunkMapper;
import org.example.smartreview.module.knowledge.mapper.KnowledgeItemMapper;
import org.example.smartreview.module.search.dto.DrawingDetailResponse;
import org.example.smartreview.module.search.dto.DrawingQaHistoryItem;
import org.example.smartreview.module.search.dto.DrawingQaRequest;
import org.example.smartreview.module.search.dto.DrawingQaResponse;
import org.example.smartreview.module.search.dto.DrawingQaSubmitResponse;
import org.example.smartreview.module.search.dto.DrawingReferenceLocation;
import org.example.smartreview.module.search.dto.DrawingSearchRequest;
import org.example.smartreview.module.search.dto.DrawingSearchResponse;
import org.example.smartreview.module.search.dto.DrawingSearchResultItem;
import org.example.smartreview.module.search.entity.DrawingQaRecord;
import org.example.smartreview.module.search.entity.Favorite;
import org.example.smartreview.module.search.entity.SearchResult;
import org.example.smartreview.module.search.mapper.DrawingQaRecordMapper;
import org.example.smartreview.module.search.mapper.FavoriteMapper;
import org.example.smartreview.module.search.mapper.SearchResultMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 中文注释：DrawingSearchService 属于图纸智能快查与专业问答模块，承载业务流程，负责领域校验、数据组装以及跨 Mapper 或外部服务的编排。 该模块会衔接检索、问答和定位引用，需要明确前后端约定及 AI 结果可信边界。
 */
@Service
public class DrawingSearchService {

    // 中文注释：图纸快查只处理 knowledge_type=drawing 的知识条目，避免把文档、规则等其他知识混入结果。
    private static final String TARGET_DRAWING = "drawing";
    // 中文注释：限制最多返回 20 条，是为了保证首页检索响应和前端卡片渲染都保持轻量。
    private static final int MAX_RESULTS = 20;

    // 中文注释：knowledgeItemMapper 用来读取图纸元数据，检索打分和详情展示都依赖这些字段。
    private final KnowledgeItemMapper knowledgeItemMapper;
    // 中文注释：aiTaskMapper 用来记录检索和专业问答任务，前端轮询和历史引用都靠 taskId 串起来。
    private final AiTaskMapper aiTaskMapper;
    // 中文注释：searchResultMapper 保存每次快查的排序结果，历史记录再次打开时不用重新打分。
    private final SearchResultMapper searchResultMapper;
    // 中文注释：favoriteMapper 负责收藏状态，结果卡片需要把收藏状态和检索结果一起返回。
    private final FavoriteMapper favoriteMapper;
    // 中文注释：searchHistoryService 封装历史记录规则，避免检索主流程直接维护历史表细节。
    private final SearchHistoryService searchHistoryService;
    // 中文注释：fileResourceService 用于从知识条目 fileId 找到实际文件，详情下载和预览都需要它。
    private final FileResourceService fileResourceService;
    // 中文注释：knowledgeChunkMapper 读取图纸分块文本，专业问答提示词需要这些上下文约束模型回答。
    private final KnowledgeChunkMapper knowledgeChunkMapper;
    // 中文注释：chunkLocationMapper 读取系统已抽取的定位点，模型返回坐标后必须用它做可信校验。
    private final ChunkLocationMapper chunkLocationMapper;
    // 中文注释：drawingQaRecordMapper 保存单次专业问答的问题、回答、定位和失败原因。
    private final DrawingQaRecordMapper drawingQaRecordMapper;
    // 中文注释：deepSeekClient 是唯一的大模型调用出口，服务层调用它是为了获得结构化回答。
    private final DeepSeekClient deepSeekClient;
    // 中文注释：objectMapper 用来把可信定位点写成 JSONB 字符串，也用来把历史 JSON 读回 DTO。
    private final ObjectMapper objectMapper;
    // 中文注释：aiTaskExecutor 用来异步执行模型调用，避免 HTTP 请求线程一直等待 DeepSeek 返回。
    private final Executor aiTaskExecutor;
    // 中文注释：uploadRoot 统一解析本地上传目录，下载文件时可用 startsWith 防止路径穿越。
    private final Path uploadRoot;

    public DrawingSearchService(
            KnowledgeItemMapper knowledgeItemMapper,
            AiTaskMapper aiTaskMapper,
            SearchResultMapper searchResultMapper,
            FavoriteMapper favoriteMapper,
            SearchHistoryService searchHistoryService,
            FileResourceService fileResourceService,
            KnowledgeChunkMapper knowledgeChunkMapper,
            ChunkLocationMapper chunkLocationMapper,
            DrawingQaRecordMapper drawingQaRecordMapper,
            DeepSeekClient deepSeekClient,
            ObjectMapper objectMapper,
            @Qualifier("aiTaskExecutor") Executor aiTaskExecutor,
            @Value("${smart-review.upload.knowledge-path:data/uploads/knowledge}") String uploadPath
    ) {
        this.knowledgeItemMapper = knowledgeItemMapper;
        this.aiTaskMapper = aiTaskMapper;
        this.searchResultMapper = searchResultMapper;
        this.favoriteMapper = favoriteMapper;
        this.searchHistoryService = searchHistoryService;
        this.fileResourceService = fileResourceService;
        this.knowledgeChunkMapper = knowledgeChunkMapper;
        this.chunkLocationMapper = chunkLocationMapper;
        this.drawingQaRecordMapper = drawingQaRecordMapper;
        this.deepSeekClient = deepSeekClient;
        this.objectMapper = objectMapper;
        this.aiTaskExecutor = aiTaskExecutor;
        // 中文注释：转绝对路径并 normalize，是为了后续拼接 storageUrl 时能可靠校验文件仍在上传目录内。
        this.uploadRoot = Path.of(uploadPath).toAbsolutePath().normalize();
    }

    @Transactional
    public DrawingSearchResponse search(Long userId, DrawingSearchRequest request) {
        long started = System.currentTimeMillis();
        String queryText = request.getQueryText().trim();
        // 中文注释：当前图纸快查先用元数据文本打分，后续可替换为关键词 + 向量召回的混合检索。
        List<ScoredItem> scoredItems = scoreDrawings(queryText);

        // 中文注释：即使不是大模型调用，也复用 ai_task 记录一次检索任务，方便历史引用和耗时追踪。
        AiTask task = new AiTask();
        task.setTaskNo("DS-" + UUID.randomUUID());
        task.setTaskType(SearchHistoryService.DRAWING_SEARCH);
        task.setUserId(userId);
        task.setInputText(queryText);
        task.setStatus("success");
        task.setProgress(100);
        task.setStartTime(OffsetDateTime.now());
        task.setEndTime(OffsetDateTime.now());
        task.setDurationMs(System.currentTimeMillis() - started);
        aiTaskMapper.insert(task);

        Set<Long> favoriteIds = favoriteIds(userId);
        List<DrawingSearchResultItem> records = new ArrayList<>();
        int rank = 1;
        for (ScoredItem scored : scoredItems) {
            SearchResult result = new SearchResult();
            result.setTaskId(task.getId());
            result.setKnowledgeItemId(scored.item().getId());
            result.setRelevanceScore(scored.score());
            result.setRankNo(rank);
            searchResultMapper.insert(result);
            records.add(toResultItem(
                    result.getId(),
                    scored.item(),
                    scored.score(),
                    rank,
                    favoriteIds.contains(scored.item().getId()),
                    relatedLocations(scored.item().getId(), queryText)
            ));
            rank++;
        }

        searchHistoryService.record(userId, task.getId(), queryText, records.size());
        return new DrawingSearchResponse(task.getId(), queryText, records.size(), task.getDurationMs(), records);
    }

    public DrawingSearchResponse resultsByTask(Long userId, Long taskId) {
        // 中文注释：先按 taskId 取任务，是为了校验历史结果必须属于当前用户，不能直接按 taskId 拉结果。
        AiTask task = aiTaskMapper.selectById(taskId);
        if (task == null || !userId.equals(task.getUserId())) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        // 中文注释：历史引用需要复用当时保存的排序结果，所以这里读 search_result 而不是重新执行 search。
        List<SearchResult> results = searchResultMapper.selectList(new LambdaQueryWrapper<SearchResult>()
                .eq(SearchResult::getTaskId, taskId)
                .orderByAsc(SearchResult::getRankNo));
        // 中文注释：结果表只保存 knowledgeItemId，批量取 KnowledgeItem 可以减少逐条查询。
        Map<Long, KnowledgeItem> itemMap = knowledgeItemMap(results.stream()
                .map(SearchResult::getKnowledgeItemId)
                .toList());
        Set<Long> favoriteIds = favoriteIds(userId);
        List<DrawingSearchResultItem> records = results.stream()
                .map(result -> toResultItem(
                        result.getId(),
                        itemMap.get(result.getKnowledgeItemId()),
                        result.getRelevanceScore(),
                        result.getRankNo(),
                        favoriteIds.contains(result.getKnowledgeItemId()),
                        relatedLocations(result.getKnowledgeItemId(), task.getInputText())))
                .filter(item -> item.knowledgeItemId() != null)
                .toList();
        return new DrawingSearchResponse(task.getId(), task.getInputText(), records.size(), defaultLong(task.getDurationMs()), records);
    }

    public List<DrawingSearchResultItem> listFavorites(Long userId) {
        List<Favorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getTargetType, TARGET_DRAWING)
                .orderByDesc(Favorite::getCreatedAt));
        Map<Long, KnowledgeItem> itemMap = knowledgeItemMap(favorites.stream()
                .map(Favorite::getTargetId)
                .toList());
        return favorites.stream()
                .map(favorite -> toResultItem(null, itemMap.get(favorite.getTargetId()), BigDecimal.ZERO, null, true, List.of()))
                .filter(item -> item.knowledgeItemId() != null)
                .toList();
    }

    @Transactional
    public boolean toggleFavorite(Long userId, Long knowledgeItemId) {
        Favorite existing = favoriteMapper.selectOne(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getTargetType, TARGET_DRAWING)
                .eq(Favorite::getTargetId, knowledgeItemId));
        if (existing != null) {
            favoriteMapper.deleteById(existing.getId());
            return false;
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setTargetType(TARGET_DRAWING);
        favorite.setTargetId(knowledgeItemId);
        favoriteMapper.insert(favorite);
        return true;
    }

    public DrawingDetailResponse detail(Long userId, Long knowledgeItemId) {
        KnowledgeItem item = getDrawingItem(knowledgeItemId);
        return new DrawingDetailResponse(
                item.getId(),
                item.getFileId(),
                item.getTitle(),
                item.getDrawingCode(),
                item.getDrawingName(),
                item.getProjectName(),
                item.getContractNo(),
                item.getVersion(),
                item.getPublishDate(),
                item.getProfessionalCode(),
                item.getDisciplineName(),
                item.getSystemCode(),
                item.getSystemSource(),
                item.getAuthor(),
                item.getKeywords(),
                item.getSummary(),
                item.getEffectiveStatus(),
                item.getReviewStatus(),
                previewAvailable(item),
                allowedLocations(item.getId())
        );
    }

    public KnowledgePreviewResource downloadOriginal(Long userId, Long knowledgeItemId) {
        KnowledgeItem item = getDrawingItem(knowledgeItemId);
        FileResource resource = getFileResource(item);
        Path path = uploadRoot.resolve(resource.getStorageUrl()).normalize();
        if (!path.startsWith(uploadRoot) || !Files.exists(path)) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        return KnowledgePreviewResource.of(resource.getOriginalName(), "application/pdf", new FileSystemResource(path));
    }

    @Transactional
    public DrawingQaSubmitResponse submitProfessionalQa(Long userId, Long knowledgeItemId, DrawingQaRequest request) {
        // 中文注释：先校验图纸存在且类型正确，避免对非图纸知识条目启动专业问答任务。
        KnowledgeItem item = getDrawingItem(knowledgeItemId);
        // 中文注释：去掉首尾空白是为了让任务输入、历史展示和模型提示词保持一致。
        String question = request.getQuestion().trim();

        // 中文注释：先创建 ai_task，是因为前端需要立即拿到 taskId 轮询异步问答状态。
        AiTask task = new AiTask();
        task.setTaskNo("QA-" + UUID.randomUUID());
        task.setTaskType("drawing_professional_qa");
        task.setUserId(userId);
        task.setInputText(question);
        task.setStatus("processing");
        task.setProgress(0);
        task.setStartTime(OffsetDateTime.now());
        task.setModelProvider("deepseek");
        task.setModelName("deepseek-chat");
        aiTaskMapper.insert(task);

        // 中文注释：再创建 drawing_qa_record，是为了把任务状态和具体图纸问答内容分开存储。
        DrawingQaRecord record = new DrawingQaRecord();
        record.setTaskId(task.getId());
        record.setKnowledgeItemId(item.getId());
        record.setQuestion(question);
        record.setStatus("processing");
        record.setCreatedBy(userId);
        drawingQaRecordMapper.insert(record);

        // 中文注释：专业问答耗时不可控，接口只创建任务并立即返回，真实模型调用交给 AI 线程池异步完成。
        aiTaskExecutor.execute(() -> completeProfessionalQa(task.getId(), record.getId(), item.getId(), question));
        return new DrawingQaSubmitResponse(task.getId(), record.getId(), "processing");
    }

    public DrawingQaResponse getProfessionalQa(Long userId, Long taskId) {
        // 中文注释：轮询接口先校验任务归属，防止用户通过猜 taskId 读取别人的问答结果。
        AiTask task = aiTaskMapper.selectById(taskId);
        if (task == null || !userId.equals(task.getUserId())) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        // 中文注释：专业问答当前是一任务一记录，所以按 taskId 取 limit 1 即可。
        DrawingQaRecord record = drawingQaRecordMapper.selectOne(new LambdaQueryWrapper<DrawingQaRecord>()
                .eq(DrawingQaRecord::getTaskId, taskId)
                .last("limit 1"));
        if (record == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return new DrawingQaResponse(
                task.getId(),
                record.getId(),
                record.getKnowledgeItemId(),
                record.getStatus(),
                record.getAnswer(),
                parseLocations(record.getAnswerLocations()),
                record.getErrorMessage()
        );
    }

    public List<DrawingQaHistoryItem> listProfessionalQaHistory(Long userId, Long knowledgeItemId) {
        return drawingQaRecordMapper.selectList(new LambdaQueryWrapper<DrawingQaRecord>()
                        .eq(DrawingQaRecord::getCreatedBy, userId)
                        .eq(DrawingQaRecord::getKnowledgeItemId, knowledgeItemId)
                        .orderByDesc(DrawingQaRecord::getCreatedAt))
                .stream()
                .map(record -> new DrawingQaHistoryItem(
                        record.getTaskId(),
                        record.getId(),
                        record.getKnowledgeItemId(),
                        record.getStatus(),
                        record.getQuestion(),
                        record.getAnswer(),
                        parseLocations(record.getAnswerLocations()),
                        record.getErrorMessage(),
                        record.getCreatedAt()
                ))
                .toList();
    }

    private void completeProfessionalQa(Long taskId, Long qaRecordId, Long knowledgeItemId, String question) {
        long started = System.currentTimeMillis();
        try {
            // 中文注释：异步执行前再次读取图纸，避免任务排队期间图纸被删除或类型被修改。
            KnowledgeItem item = getDrawingItem(knowledgeItemId);
            // 中文注释：allowedLocations 是系统可信定位点集合，后面用它过滤模型返回坐标。
            List<DrawingReferenceLocation> allowedLocations = allowedLocations(knowledgeItemId);
            // 中文注释：提示词中只提供系统已抽取的定位点，模型不能凭空生成可点击坐标。
            DeepSeekQaResult result = deepSeekClient.ask(systemPrompt(), userPrompt(item, question, allowedLocations));
            // 中文注释：模型返回的 locations 必须命中 allowedLocations，避免前端高亮不存在或不可信的区域。
            List<DrawingReferenceLocation> trustedLocations = trustedLocations(toDrawingLocations(result.locations()), allowedLocations);

            // 中文注释：模型回答成功后先更新问答记录，保证前端拿到的是答案和定位一起进入 success 的记录。
            DrawingQaRecord record = drawingQaRecordMapper.selectById(qaRecordId);
            record.setAnswer(result.answer());
            record.setAnswerLocations(writeLocations(trustedLocations));
            record.setStatus("success");
            record.setErrorMessage(null);
            drawingQaRecordMapper.updateById(record);

            // 中文注释：再更新 ai_task，原因是任务状态代表整个异步流程是否完成。
            AiTask task = aiTaskMapper.selectById(taskId);
            task.setStatus("success");
            task.setProgress(100);
            task.setEndTime(OffsetDateTime.now());
            task.setDurationMs(System.currentTimeMillis() - started);
            aiTaskMapper.updateById(task);
        } catch (Exception e) {
            // 中文注释：异步线程不能把异常抛回请求线程，因此必须把失败状态和错误摘要写回任务表。
            markQaFailed(taskId, qaRecordId, errorSummary(e), System.currentTimeMillis() - started);
        }
    }

    private void markQaFailed(Long taskId, Long qaRecordId, String errorMessage, long durationMs) {
        // 中文注释：问答记录保存失败原因，前端详情页可以直接展示本次问答为什么失败。
        DrawingQaRecord record = drawingQaRecordMapper.selectById(qaRecordId);
        if (record != null) {
            record.setStatus("failed");
            record.setErrorMessage(errorMessage);
            drawingQaRecordMapper.updateById(record);
        }
        // 中文注释：任务表也同步失败状态，前端轮询任务时不用额外理解 drawing_qa_record。
        AiTask task = aiTaskMapper.selectById(taskId);
        if (task != null) {
            task.setStatus("failed");
            task.setProgress(100);
            task.setErrorMessage(errorMessage);
            task.setEndTime(OffsetDateTime.now());
            task.setDurationMs(durationMs);
            aiTaskMapper.updateById(task);
        }
    }

    private KnowledgeItem getDrawingItem(Long knowledgeItemId) {
        KnowledgeItem item = knowledgeItemMapper.selectById(knowledgeItemId);
        if (item == null || !TARGET_DRAWING.equals(item.getKnowledgeType())) {
            throw new BizException(ResultCode.KNOWLEDGE_NOT_FOUND);
        }
        return item;
    }

    private FileResource getFileResource(KnowledgeItem item) {
        if (item.getFileId() == null) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        FileResource resource = fileResourceService.getById(item.getFileId());
        if (resource == null || !StringUtils.hasText(resource.getStorageUrl())) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        return resource;
    }

    private boolean previewAvailable(KnowledgeItem item) {
        try {
            FileResource resource = getFileResource(item);
            Path path = uploadRoot.resolve(resource.getStorageUrl()).normalize();
            return path.startsWith(uploadRoot) && Files.exists(path);
        } catch (BizException e) {
            return false;
        }
    }

    private List<DrawingReferenceLocation> allowedLocations(Long knowledgeItemId) {
        List<KnowledgeChunk> chunks = knowledgeChunkMapper.selectList(new LambdaQueryWrapper<KnowledgeChunk>()
                .eq(KnowledgeChunk::getKnowledgeItemId, knowledgeItemId)
                .orderByAsc(KnowledgeChunk::getPageNo)
                .orderByAsc(KnowledgeChunk::getSortNo)
                .last("limit 50"));
        if (chunks.isEmpty()) {
            return List.of();
        }
        Map<Long, KnowledgeChunk> chunkMap = chunks.stream()
                .collect(Collectors.toMap(KnowledgeChunk::getId, Function.identity(), (left, right) -> left));
        List<ChunkLocation> locations = chunkLocationMapper.selectList(new LambdaQueryWrapper<ChunkLocation>()
                .in(ChunkLocation::getChunkId, chunkMap.keySet())
                .orderByAsc(ChunkLocation::getPageNo)
                .orderByAsc(ChunkLocation::getId));
        return locations.stream()
                .map(location -> new DrawingReferenceLocation(
                        labelFor(location),
                        location.getPageNo(),
                        decimal(location.getX()),
                        decimal(location.getY()),
                        decimal(location.getWidth()),
                        decimal(location.getHeight()),
                        location.getLocateText()
                ))
                .toList();
    }

    private String systemPrompt() {
        // 中文注释：systemPrompt 专门约束模型角色、输出 JSON 结构和坐标可信边界，避免用户问题覆盖这些规则。
        return """
                You are a professional engineering drawing QA assistant.
                Answer only from the provided drawing metadata and context.
                Return JSON only: {"answer":"...","locations":[{"label":"...","pageNo":1,"x":"0","y":"0","width":"0","height":"0","locateText":"..."}]}.
                Only include locations that exactly match one of the allowed location references. Do not invent coordinates.
                """;
    }

    private String userPrompt(KnowledgeItem item, String question, List<DrawingReferenceLocation> allowedLocations) {
        // 中文注释：用户提示词把图纸元数据、分块文本和允许定位点放在一起，减少模型越界回答。
        return """
                Drawing metadata:
                Title: %s
                Drawing code: %s
                Drawing name: %s
                Project: %s
                Version: %s
                Publish date: %s
                Effective status: %s
                Review status: %s
                Professional code: %s
                Discipline: %s
                System: %s
                Source library: %s
                Keywords: %s
                Summary: %s

                Drawing context:
                %s

                Allowed locations:
                %s

                Professional question:
                %s
                """.formatted(
                defaultString(item.getTitle()),
                defaultString(item.getDrawingCode()),
                defaultString(item.getDrawingName()),
                defaultString(item.getProjectName()),
                defaultString(item.getVersion()),
                defaultString(item.getPublishDate()),
                defaultString(item.getEffectiveStatus()),
                defaultString(item.getReviewStatus()),
                defaultString(item.getProfessionalCode()),
                defaultString(item.getDisciplineName()),
                defaultString(item.getSystemCode()),
                defaultString(item.getSystemSource()),
                defaultString(item.getKeywords()),
                defaultString(item.getSummary()),
                chunkContext(item.getId()),
                writeLocations(allowedLocations),
                question
        );
    }

    private String chunkContext(Long knowledgeItemId) {
        // 中文注释：只取前 12 个分块是为了控制 prompt 长度，避免一次问答塞入过多图纸文本导致模型超时或费用过高。
        return knowledgeChunkMapper.selectList(new LambdaQueryWrapper<KnowledgeChunk>()
                        .eq(KnowledgeChunk::getKnowledgeItemId, knowledgeItemId)
                        .orderByAsc(KnowledgeChunk::getPageNo)
                        .orderByAsc(KnowledgeChunk::getSortNo)
                        .last("limit 12"))
                .stream()
                .map(chunk -> "Page " + defaultString(chunk.getPageNo()) + ": " + defaultString(chunk.getChunkText()))
                .collect(Collectors.joining("\n"));
    }

    private List<DrawingReferenceLocation> trustedLocations(
            List<DrawingReferenceLocation> modelLocations,
            List<DrawingReferenceLocation> allowedLocations
    ) {
        if (modelLocations == null || modelLocations.isEmpty() || allowedLocations.isEmpty()) {
            return List.of();
        }
        // 中文注释：定位可信边界只比较页码和矩形坐标，label 文案不同不影响同一系统定位点的匹配。
        Set<String> allowedKeys = allowedLocations.stream().map(this::locationKey).collect(Collectors.toSet());
        return modelLocations.stream()
                .filter(location -> allowedKeys.contains(locationKey(location)))
                .toList();
    }

    private List<DrawingReferenceLocation> toDrawingLocations(List<AiReferenceLocation> aiLocations) {
        if (aiLocations == null || aiLocations.isEmpty()) {
            return List.of();
        }
        // 中文注释：AI 层 DTO 转成图纸业务 DTO，是为了让 search 模块继续使用自己的响应结构。
        return aiLocations.stream()
                .map(location -> new DrawingReferenceLocation(
                        location.label(),
                        location.pageNo(),
                        location.x(),
                        location.y(),
                        location.width(),
                        location.height(),
                        location.locateText()
                ))
                .toList();
    }

    private String writeLocations(List<DrawingReferenceLocation> locations) {
        try {
            // 中文注释：问答定位以 JSON 字符串落库，是因为 drawing_qa_record.answer_locations 使用 JSONB 保存多区域引用。
            return objectMapper.writeValueAsString(locations == null ? List.of() : locations);
        } catch (JsonProcessingException e) {
            // 中文注释：定位序列化失败时保留空数组，避免因为高亮信息失败导致整条回答不可保存。
            return "[]";
        }
    }

    private List<DrawingReferenceLocation> parseLocations(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            // 中文注释：历史问答返回前要把 JSONB 字符串还原成 DTO，前端才能直接渲染高亮区域。
            return objectMapper.readValue(json, new TypeReference<List<DrawingReferenceLocation>>() {
            });
        } catch (Exception e) {
            // 中文注释：历史脏数据或旧格式解析失败时降级为空定位，不影响回答正文展示。
            return List.of();
        }
    }

    private String errorSummary(Exception e) {
        String message = e.getMessage();
        if (!StringUtils.hasText(message)) {
            return "ai_call_failed";
        }
        // 中文注释：把底层异常归一成前端可展示、可统计的 AI 错误类型。
        String normalized = message.toLowerCase(Locale.ROOT);
        if (normalized.contains("401") || normalized.contains("unauthorized")) {
            return "unauthorized";
        }
        if (normalized.contains("429") || normalized.contains("rate")) {
            return "rate_limit";
        }
        if (normalized.contains("timeout") || normalized.contains("timed out")) {
            return "timeout";
        }
        if (normalized.contains("invalid_response")) {
            return "invalid_response";
        }
        if (normalized.contains("deepseek_api_key_missing")) {
            return "unauthorized";
        }
        if (normalized.contains("insufficient_balance")) {
            return "insufficient_balance";
        }
        return "ai_call_failed";
    }

    private String locationKey(DrawingReferenceLocation location) {
        // 中文注释：locationKey 只拼页码和矩形坐标，原因是 label/locateText 可变，但坐标才是高亮可信依据。
        return List.of(
                defaultString(location.pageNo()),
                defaultString(location.x()),
                defaultString(location.y()),
                defaultString(location.width()),
                defaultString(location.height())
        ).stream().collect(Collectors.joining("|"));
    }

    private String labelFor(ChunkLocation location) {
        // 中文注释：优先使用 locateText，是为了让定位按钮展示更接近图纸上的可读内容。
        if (StringUtils.hasText(location.getLocateText())) {
            return "Page " + location.getPageNo() + " - " + location.getLocateText();
        }
        return "Page " + location.getPageNo();
    }

    private String decimal(BigDecimal value) {
        // 中文注释：去掉 BigDecimal 尾随 0，是为了让数据库坐标和模型返回坐标更容易字符串匹配。
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }

    private List<ScoredItem> scoreDrawings(String queryText) {
        // 中文注释：这里只查启用状态的图纸，停用知识条目不应该出现在业务检索结果里。
        return knowledgeItemMapper.selectList(new LambdaQueryWrapper<KnowledgeItem>()
                        .eq(KnowledgeItem::getKnowledgeType, TARGET_DRAWING)
                        .eq(KnowledgeItem::getStatus, 1))
                .stream()
                .map(item -> new ScoredItem(item, score(queryText, searchableText(item))))
                .filter(item -> item.score().compareTo(BigDecimal.ZERO) > 0)
                .sorted(Comparator.comparing(ScoredItem::score).reversed()
                        .thenComparing(item -> defaultString(item.item().getTitle())))
                .limit(MAX_RESULTS)
                .toList();
    }

    private BigDecimal score(String queryText, String targetText) {
        Set<String> queryTokens = queryTokens(queryText);
        Set<String> targetTokens = tokens(targetText);
        if (queryTokens.isEmpty() || targetTokens.isEmpty()) {
            return BigDecimal.ZERO;
        }
        // 中文注释：用查询词命中比例生成基础分，保证没有向量索引时仍可完成可解释的快速检索。
        long matched = queryTokens.stream().filter(targetTokens::contains).count();
        BigDecimal baseScore = BigDecimal.valueOf(matched)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(queryTokens.size()), 2, RoundingMode.HALF_UP);
        String normalizedQuery = normalize(queryText);
        String normalizedTarget = normalize(targetText);
        if (StringUtils.hasText(normalizedQuery) && normalizedTarget.contains(normalizedQuery)) {
            baseScore = baseScore.max(new BigDecimal("85.00"));
        }
        // 中文注释：最高限制在 99，给未来向量召回或人工置顶结果保留排序空间。
        return baseScore.min(new BigDecimal("99.00"));
    }

    private Set<String> queryTokens(String text) {
        Set<String> queryTokens = new HashSet<>(tokens(text));
        String normalized = normalize(text);
        queryTokens.removeAll(Set.of(
                "查询", "某", "指定", "相关", "包含", "当前", "下", "的", "和", "与",
                "查", "询", "指", "定", "相", "关", "包", "含", "当", "前"
        ));
        if (normalized.contains("系统")) {
            queryTokens.addAll(Set.of("system", "systems"));
        }
        if (normalized.contains("图纸")) {
            queryTokens.addAll(Set.of("drawing", "drawings", "blueprint", "blueprints"));
        }
        if (normalized.contains("布置图")) {
            queryTokens.addAll(Set.of("layout", "plan", "routing", "blueprint", "blueprints"));
        }
        if (normalized.contains("流程图")) {
            queryTokens.addAll(Set.of("flow", "process", "routing"));
        }
        if (normalized.contains("专业")) {
            queryTokens.addAll(Set.of("professional", "discipline", "mechanical", "electrical", "mep"));
        }
        if (normalized.contains("图号") || normalized.contains("图纸编码") || normalized.contains("编号")) {
            queryTokens.addAll(Set.of("drw", "drawing", "code"));
        }
        return queryTokens;
    }

    private Set<String> tokens(String text) {
        String normalized = normalize(text);
        Set<String> tokens = new HashSet<>();
        for (String part : normalized.split("[^\\p{IsHan}a-z0-9]+")) {
            if (StringUtils.hasText(part)) {
                tokens.add(part);
            }
        }
        normalized.codePoints()
                .filter(Character::isIdeographic)
                .mapToObj(Character::toString)
                .forEach(tokens::add);
        return tokens;
    }

    private String searchableText(KnowledgeItem item) {
        return String.join(" ",
                defaultString(item.getTitle()),
                defaultString(item.getDrawingCode()),
                defaultString(item.getDrawingName()),
                defaultString(item.getProjectName()),
                defaultString(item.getProfessionalCode()),
                defaultString(item.getDisciplineName()),
                defaultString(item.getSystemCode()),
                defaultString(item.getKeywords()),
                defaultString(item.getSummary()));
    }

    private List<DrawingReferenceLocation> relatedLocations(Long knowledgeItemId, String queryText) {
        List<KnowledgeChunk> chunks = knowledgeChunkMapper.selectList(new LambdaQueryWrapper<KnowledgeChunk>()
                .eq(KnowledgeChunk::getKnowledgeItemId, knowledgeItemId)
                .orderByAsc(KnowledgeChunk::getPageNo)
                .orderByAsc(KnowledgeChunk::getSortNo)
                .last("limit 30"));
        List<KnowledgeChunk> matchedChunks = chunks.stream()
                .map(chunk -> new ScoredChunk(chunk, score(queryText, defaultString(chunk.getChunkText()) + " " + defaultString(chunk.getChunkSummary()))))
                .filter(scored -> scored.score().compareTo(BigDecimal.ZERO) > 0)
                .sorted(Comparator.comparing(ScoredChunk::score).reversed()
                        .thenComparing(scored -> defaultString(scored.chunk().getPageNo()))
                        .thenComparing(scored -> defaultString(scored.chunk().getSortNo())))
                .limit(3)
                .map(ScoredChunk::chunk)
                .toList();
        if (matchedChunks.isEmpty()) {
            return List.of();
        }
        Map<Long, KnowledgeChunk> chunkMap = matchedChunks.stream()
                .collect(Collectors.toMap(KnowledgeChunk::getId, Function.identity(), (left, right) -> left, LinkedHashMap::new));
        return chunkLocationMapper.selectList(new LambdaQueryWrapper<ChunkLocation>()
                        .in(ChunkLocation::getChunkId, chunkMap.keySet())
                        .orderByAsc(ChunkLocation::getPageNo)
                        .orderByAsc(ChunkLocation::getId))
                .stream()
                .limit(3)
                .map(location -> new DrawingReferenceLocation(
                        labelFor(location),
                        location.getPageNo(),
                        decimal(location.getX()),
                        decimal(location.getY()),
                        decimal(location.getWidth()),
                        decimal(location.getHeight()),
                        location.getLocateText()
                ))
                .toList();
    }

    private Set<Long> favoriteIds(Long userId) {
        return favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                        .eq(Favorite::getUserId, userId)
                        .eq(Favorite::getTargetType, TARGET_DRAWING))
                .stream()
                .map(Favorite::getTargetId)
                .collect(Collectors.toSet());
    }

    private Map<Long, KnowledgeItem> knowledgeItemMap(List<Long> itemIds) {
        if (itemIds == null || itemIds.isEmpty()) {
            return Map.of();
        }
        return knowledgeItemMapper.selectBatchIds(itemIds).stream()
                .collect(Collectors.toMap(KnowledgeItem::getId, Function.identity(), (left, right) -> left, LinkedHashMap::new));
    }

    private DrawingSearchResultItem toResultItem(
            Long resultId,
            KnowledgeItem item,
            BigDecimal score,
            Integer rankNo,
            boolean favorite,
            List<DrawingReferenceLocation> locations
    ) {
        if (item == null) {
            return new DrawingSearchResultItem(resultId, null, null, null, null, null, null, null, score, rankNo, favorite, List.of());
        }
        return new DrawingSearchResultItem(
                resultId,
                item.getId(),
                item.getTitle(),
                item.getDrawingCode(),
                item.getDrawingName(),
                item.getProjectName(),
                item.getVersion(),
                item.getProfessionalCode(),
                score == null ? BigDecimal.ZERO : score,
                rankNo,
                favorite,
                locations == null ? List.of() : locations
        );
    }

    private String normalize(String text) {
        return defaultString(text).toLowerCase(Locale.ROOT).trim();
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }

    private String defaultString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private record ScoredItem(KnowledgeItem item, BigDecimal score) {
    }

    private record ScoredChunk(KnowledgeChunk chunk, BigDecimal score) {
    }
}
