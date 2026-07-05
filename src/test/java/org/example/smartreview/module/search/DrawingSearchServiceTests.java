package org.example.smartreview.module.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.Executor;
import org.example.smartreview.module.ai.entity.AiTask;
import org.example.smartreview.module.ai.mapper.AiTaskMapper;
import org.example.smartreview.module.ai.mapper.dto.DeepSeekQaResult;
import org.example.smartreview.module.ai.service.DeepSeekClient;
import org.example.smartreview.module.file.service.FileResourceService;
import org.example.smartreview.module.knowledge.entity.ChunkLocation;
import org.example.smartreview.module.knowledge.entity.KnowledgeChunk;
import org.example.smartreview.module.knowledge.entity.KnowledgeItem;
import org.example.smartreview.module.knowledge.mapper.ChunkLocationMapper;
import org.example.smartreview.module.knowledge.mapper.KnowledgeChunkMapper;
import org.example.smartreview.module.knowledge.mapper.KnowledgeItemMapper;
import org.example.smartreview.module.search.dto.DrawingQaRequest;
import org.example.smartreview.module.search.dto.DrawingSearchRequest;
import org.example.smartreview.module.search.entity.DrawingQaRecord;
import org.example.smartreview.module.search.mapper.DrawingQaRecordMapper;
import org.example.smartreview.module.search.mapper.FavoriteMapper;
import org.example.smartreview.module.search.mapper.SearchResultMapper;
import org.example.smartreview.module.search.service.DrawingSearchService;
import org.example.smartreview.module.search.service.SearchHistoryService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DrawingSearchServiceTests {

    @Test
    void professionalQaPromptIncludesStatusFieldsFromDrawingMetadata() {
        KnowledgeItemMapper knowledgeItemMapper = mock(KnowledgeItemMapper.class);
        AiTaskMapper aiTaskMapper = mock(AiTaskMapper.class);
        SearchResultMapper searchResultMapper = mock(SearchResultMapper.class);
        FavoriteMapper favoriteMapper = mock(FavoriteMapper.class);
        SearchHistoryService searchHistoryService = mock(SearchHistoryService.class);
        FileResourceService fileResourceService = mock(FileResourceService.class);
        KnowledgeChunkMapper knowledgeChunkMapper = mock(KnowledgeChunkMapper.class);
        ChunkLocationMapper chunkLocationMapper = mock(ChunkLocationMapper.class);
        DrawingQaRecordMapper drawingQaRecordMapper = mock(DrawingQaRecordMapper.class);
        DeepSeekClient deepSeekClient = mock(DeepSeekClient.class);
        Executor sameThreadExecutor = Runnable::run;
        DrawingSearchService service = new DrawingSearchService(
                knowledgeItemMapper,
                aiTaskMapper,
                searchResultMapper,
                favoriteMapper,
                searchHistoryService,
                fileResourceService,
                knowledgeChunkMapper,
                chunkLocationMapper,
                drawingQaRecordMapper,
                deepSeekClient,
                new ObjectMapper(),
                sameThreadExecutor,
                "data/uploads/knowledge"
        );

        KnowledgeItem item = new KnowledgeItem();
        item.setId(88L);
        item.setKnowledgeType("drawing");
        item.setTitle("Cooling layout");
        item.setVersion("Archive");
        item.setPublishDate(LocalDate.of(2026, 6, 1));
        item.setEffectiveStatus("effective");
        item.setReviewStatus("approved");
        when(knowledgeItemMapper.selectById(88L)).thenReturn(item);
        when(knowledgeChunkMapper.selectList(any())).thenReturn(List.of());
        when(deepSeekClient.ask(any(), any())).thenReturn(new DeepSeekQaResult("2026-06-01", List.of()));
        when(drawingQaRecordMapper.selectById(1L)).thenReturn(new DrawingQaRecord());
        when(aiTaskMapper.selectById(1L)).thenReturn(new AiTask());
        org.mockito.Mockito.doAnswer(invocation -> {
            AiTask task = invocation.getArgument(0);
            task.setId(1L);
            return 1;
        }).when(aiTaskMapper).insert(any(AiTask.class));
        org.mockito.Mockito.doAnswer(invocation -> {
            DrawingQaRecord record = invocation.getArgument(0);
            record.setId(1L);
            return 1;
        }).when(drawingQaRecordMapper).insert(any(DrawingQaRecord.class));

        DrawingQaRequest request = new DrawingQaRequest();
        request.setQuestion("What is the publication date, version, and effective status?");
        service.submitProfessionalQa(5L, 88L, request);

        ArgumentCaptor<String> userPrompt = ArgumentCaptor.forClass(String.class);
        verify(deepSeekClient).ask(any(), userPrompt.capture());
        assertThat(userPrompt.getValue()).contains("Publish date: 2026-06-01");
        assertThat(userPrompt.getValue()).contains("Version: Archive");
        assertThat(userPrompt.getValue()).contains("Effective status: effective");
        assertThat(userPrompt.getValue()).contains("Review status: approved");
    }

    @Test
    void professionalQaHistoryReturnsCurrentDrawingRecordsNewestFirst() {
        KnowledgeItemMapper knowledgeItemMapper = mock(KnowledgeItemMapper.class);
        AiTaskMapper aiTaskMapper = mock(AiTaskMapper.class);
        SearchResultMapper searchResultMapper = mock(SearchResultMapper.class);
        FavoriteMapper favoriteMapper = mock(FavoriteMapper.class);
        SearchHistoryService searchHistoryService = mock(SearchHistoryService.class);
        FileResourceService fileResourceService = mock(FileResourceService.class);
        KnowledgeChunkMapper knowledgeChunkMapper = mock(KnowledgeChunkMapper.class);
        ChunkLocationMapper chunkLocationMapper = mock(ChunkLocationMapper.class);
        DrawingQaRecordMapper drawingQaRecordMapper = mock(DrawingQaRecordMapper.class);
        DeepSeekClient deepSeekClient = mock(DeepSeekClient.class);
        DrawingSearchService service = new DrawingSearchService(
                knowledgeItemMapper,
                aiTaskMapper,
                searchResultMapper,
                favoriteMapper,
                searchHistoryService,
                fileResourceService,
                knowledgeChunkMapper,
                chunkLocationMapper,
                drawingQaRecordMapper,
                deepSeekClient,
                new ObjectMapper(),
                Runnable::run,
                "data/uploads/knowledge"
        );

        DrawingQaRecord record = new DrawingQaRecord();
        record.setId(801L);
        record.setTaskId(701L);
        record.setKnowledgeItemId(88L);
        record.setQuestion("What is the publication date?");
        record.setAnswer("The publication date is 1900-01-01.");
        record.setStatus("success");
        record.setAnswerLocations("[{\"label\":\"Open page 1\",\"pageNo\":1,\"x\":\"5\",\"y\":\"6\",\"width\":\"70\",\"height\":\"30\",\"locateText\":\"date\"}]");
        record.setCreatedBy(5L);
        record.setCreatedAt(OffsetDateTime.parse("2026-07-02T09:15:00+08:00"));
        when(drawingQaRecordMapper.selectList(any())).thenReturn(List.of(record));

        var history = service.listProfessionalQaHistory(5L, 88L);

        assertThat(history).hasSize(1);
        assertThat(history.get(0).taskId()).isEqualTo(701L);
        assertThat(history.get(0).qaRecordId()).isEqualTo(801L);
        assertThat(history.get(0).knowledgeItemId()).isEqualTo(88L);
        assertThat(history.get(0).question()).isEqualTo("What is the publication date?");
        assertThat(history.get(0).answer()).isEqualTo("The publication date is 1900-01-01.");
        assertThat(history.get(0).locations()).hasSize(1);
        assertThat(history.get(0).locations().get(0).pageNo()).isEqualTo(1);
        assertThat(history.get(0).createdAt()).isEqualTo(OffsetDateTime.parse("2026-07-02T09:15:00+08:00"));
    }

    @Test
    void drawingSearchTemplatesCanFindDrawingsWithoutExactDrawingCode() {
        KnowledgeItemMapper knowledgeItemMapper = mock(KnowledgeItemMapper.class);
        AiTaskMapper aiTaskMapper = mock(AiTaskMapper.class);
        SearchResultMapper searchResultMapper = mock(SearchResultMapper.class);
        FavoriteMapper favoriteMapper = mock(FavoriteMapper.class);
        SearchHistoryService searchHistoryService = mock(SearchHistoryService.class);
        FileResourceService fileResourceService = mock(FileResourceService.class);
        KnowledgeChunkMapper knowledgeChunkMapper = mock(KnowledgeChunkMapper.class);
        ChunkLocationMapper chunkLocationMapper = mock(ChunkLocationMapper.class);
        DrawingQaRecordMapper drawingQaRecordMapper = mock(DrawingQaRecordMapper.class);
        DeepSeekClient deepSeekClient = mock(DeepSeekClient.class);
        DrawingSearchService service = new DrawingSearchService(
                knowledgeItemMapper,
                aiTaskMapper,
                searchResultMapper,
                favoriteMapper,
                searchHistoryService,
                fileResourceService,
                knowledgeChunkMapper,
                chunkLocationMapper,
                drawingQaRecordMapper,
                deepSeekClient,
                new ObjectMapper(),
                Runnable::run,
                "data/uploads/knowledge"
        );

        KnowledgeItem pneumatic = new KnowledgeItem();
        pneumatic.setId(88L);
        pneumatic.setKnowledgeType("drawing");
        pneumatic.setStatus(1);
        pneumatic.setTitle("Library of Congress pneumatic tube system blueprints");
        pneumatic.setDrawingCode("DRW-MEP-LOC-006");
        pneumatic.setDrawingName("Pneumatic tube conveying machinery engineering drawings");
        pneumatic.setProjectName("Library of Congress Conveying System Reference Set");
        pneumatic.setProfessionalCode("MEP");
        pneumatic.setDisciplineName("Mechanical and Electrical");
        pneumatic.setSystemCode("PNEU");
        pneumatic.setKeywords("pneumatic tube,conveying machinery,mechanical,blueprint,archive");
        pneumatic.setSummary("Public-domain mechanical system blueprint reference for conveying equipment, routing, and MEP drawing search examples.");
        KnowledgeChunk chunk = new KnowledgeChunk();
        chunk.setId(301L);
        chunk.setKnowledgeItemId(88L);
        chunk.setPageNo(2);
        chunk.setSortNo(1);
        chunk.setChunkText("MEP system routing blueprint and conveying machinery layout.");
        ChunkLocation location = new ChunkLocation();
        location.setId(401L);
        location.setChunkId(301L);
        location.setPageNo(2);
        location.setX(new BigDecimal("12"));
        location.setY(new BigDecimal("24"));
        location.setWidth(new BigDecimal("180"));
        location.setHeight(new BigDecimal("96"));
        location.setLocateText("MEP routing area");
        when(knowledgeItemMapper.selectList(any())).thenReturn(List.of(pneumatic));
        when(knowledgeChunkMapper.selectList(any())).thenReturn(List.of(chunk));
        when(chunkLocationMapper.selectList(any())).thenReturn(List.of(location));
        when(favoriteMapper.selectList(any())).thenReturn(List.of());
        org.mockito.Mockito.doAnswer(invocation -> {
            AiTask task = invocation.getArgument(0);
            task.setId(901L);
            return 1;
        }).when(aiTaskMapper).insert(any(AiTask.class));

        for (String query : List.of(
                "查询某系统的布置图、流程图和相关专业图纸",
                "查询图纸编码包含指定编号的图纸",
                "查询某专业下与指定系统相关的图纸"
        )) {
            DrawingSearchRequest request = new DrawingSearchRequest();
            request.setQueryText(query);
            var response = service.search(5L, request);

            assertThat(response.total()).as(query).isEqualTo(1);
            assertThat(response.records().get(0).drawingCode()).as(query).isEqualTo("DRW-MEP-LOC-006");
            assertThat(response.records().get(0).relevanceScore()).as(query).isGreaterThan(BigDecimal.ZERO);
            assertThat(response.records().get(0).locations()).as(query).hasSize(1);
            assertThat(response.records().get(0).locations().get(0).pageNo()).as(query).isEqualTo(2);
            assertThat(response.records().get(0).locations().get(0).locateText()).as(query).isEqualTo("MEP routing area");
        }
    }
}
