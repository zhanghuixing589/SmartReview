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

@Service
public class DrawingSearchService {

    private static final String TARGET_DRAWING = "drawing";
    private static final int MAX_RESULTS = 20;

    private final KnowledgeItemMapper knowledgeItemMapper;
    private final AiTaskMapper aiTaskMapper;
    private final SearchResultMapper searchResultMapper;
    private final FavoriteMapper favoriteMapper;
    private final SearchHistoryService searchHistoryService;
    private final FileResourceService fileResourceService;
    private final KnowledgeChunkMapper knowledgeChunkMapper;
    private final ChunkLocationMapper chunkLocationMapper;
    private final DrawingQaRecordMapper drawingQaRecordMapper;
    private final DeepSeekClient deepSeekClient;
    private final ObjectMapper objectMapper;
    private final Executor aiTaskExecutor;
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
        this.uploadRoot = Path.of(uploadPath).toAbsolutePath().normalize();
    }

    @Transactional
    public DrawingSearchResponse search(Long userId, DrawingSearchRequest request) {
        long started = System.currentTimeMillis();
        String queryText = request.getQueryText().trim();
        List<ScoredItem> scoredItems = scoreDrawings(queryText);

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
        AiTask task = aiTaskMapper.selectById(taskId);
        if (task == null || !userId.equals(task.getUserId())) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        List<SearchResult> results = searchResultMapper.selectList(new LambdaQueryWrapper<SearchResult>()
                .eq(SearchResult::getTaskId, taskId)
                .orderByAsc(SearchResult::getRankNo));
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
        KnowledgeItem item = getDrawingItem(knowledgeItemId);
        String question = request.getQuestion().trim();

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

        DrawingQaRecord record = new DrawingQaRecord();
        record.setTaskId(task.getId());
        record.setKnowledgeItemId(item.getId());
        record.setQuestion(question);
        record.setStatus("processing");
        record.setCreatedBy(userId);
        drawingQaRecordMapper.insert(record);

        aiTaskExecutor.execute(() -> completeProfessionalQa(task.getId(), record.getId(), item.getId(), question));
        return new DrawingQaSubmitResponse(task.getId(), record.getId(), "processing");
    }

    public DrawingQaResponse getProfessionalQa(Long userId, Long taskId) {
        AiTask task = aiTaskMapper.selectById(taskId);
        if (task == null || !userId.equals(task.getUserId())) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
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
            KnowledgeItem item = getDrawingItem(knowledgeItemId);
            List<DrawingReferenceLocation> allowedLocations = allowedLocations(knowledgeItemId);
            DeepSeekQaResult result = deepSeekClient.ask(systemPrompt(), userPrompt(item, question, allowedLocations));
            List<DrawingReferenceLocation> trustedLocations = trustedLocations(toDrawingLocations(result.locations()), allowedLocations);

            DrawingQaRecord record = drawingQaRecordMapper.selectById(qaRecordId);
            record.setAnswer(result.answer());
            record.setAnswerLocations(writeLocations(trustedLocations));
            record.setStatus("success");
            record.setErrorMessage(null);
            drawingQaRecordMapper.updateById(record);

            AiTask task = aiTaskMapper.selectById(taskId);
            task.setStatus("success");
            task.setProgress(100);
            task.setEndTime(OffsetDateTime.now());
            task.setDurationMs(System.currentTimeMillis() - started);
            aiTaskMapper.updateById(task);
        } catch (Exception e) {
            markQaFailed(taskId, qaRecordId, errorSummary(e), System.currentTimeMillis() - started);
        }
    }

    private void markQaFailed(Long taskId, Long qaRecordId, String errorMessage, long durationMs) {
        DrawingQaRecord record = drawingQaRecordMapper.selectById(qaRecordId);
        if (record != null) {
            record.setStatus("failed");
            record.setErrorMessage(errorMessage);
            drawingQaRecordMapper.updateById(record);
        }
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
        return """
                You are a professional engineering drawing QA assistant.
                Answer only from the provided drawing metadata and context.
                Return JSON only: {"answer":"...","locations":[{"label":"...","pageNo":1,"x":"0","y":"0","width":"0","height":"0","locateText":"..."}]}.
                Only include locations that exactly match one of the allowed location references. Do not invent coordinates.
                """;
    }

    private String userPrompt(KnowledgeItem item, String question, List<DrawingReferenceLocation> allowedLocations) {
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
        Set<String> allowedKeys = allowedLocations.stream().map(this::locationKey).collect(Collectors.toSet());
        return modelLocations.stream()
                .filter(location -> allowedKeys.contains(locationKey(location)))
                .toList();
    }

    private List<DrawingReferenceLocation> toDrawingLocations(List<AiReferenceLocation> aiLocations) {
        if (aiLocations == null || aiLocations.isEmpty()) {
            return List.of();
        }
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
            return objectMapper.writeValueAsString(locations == null ? List.of() : locations);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    private List<DrawingReferenceLocation> parseLocations(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<DrawingReferenceLocation>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private String errorSummary(Exception e) {
        String message = e.getMessage();
        if (!StringUtils.hasText(message)) {
            return "ai_call_failed";
        }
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
        return List.of(
                defaultString(location.pageNo()),
                defaultString(location.x()),
                defaultString(location.y()),
                defaultString(location.width()),
                defaultString(location.height())
        ).stream().collect(Collectors.joining("|"));
    }

    private String labelFor(ChunkLocation location) {
        if (StringUtils.hasText(location.getLocateText())) {
            return "Page " + location.getPageNo() + " - " + location.getLocateText();
        }
        return "Page " + location.getPageNo();
    }

    private String decimal(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }

    private List<ScoredItem> scoreDrawings(String queryText) {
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
        long matched = queryTokens.stream().filter(targetTokens::contains).count();
        BigDecimal baseScore = BigDecimal.valueOf(matched)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(queryTokens.size()), 2, RoundingMode.HALF_UP);
        String normalizedQuery = normalize(queryText);
        String normalizedTarget = normalize(targetText);
        if (StringUtils.hasText(normalizedQuery) && normalizedTarget.contains(normalizedQuery)) {
            baseScore = baseScore.max(new BigDecimal("85.00"));
        }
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
