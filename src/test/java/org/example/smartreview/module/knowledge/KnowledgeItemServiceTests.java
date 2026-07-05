package org.example.smartreview.module.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import java.util.List;
import org.example.smartreview.infrastructure.parser.FilePreviewImageService;
import org.example.smartreview.module.file.entity.FileResource;
import org.example.smartreview.module.file.service.FileResourceService;
import org.example.smartreview.module.knowledge.dto.KnowledgeFileUploadResult;
import org.example.smartreview.module.knowledge.dto.KnowledgeImportResult;
import org.example.smartreview.module.knowledge.dto.KnowledgeImportRow;
import org.example.smartreview.module.knowledge.dto.KnowledgeItemRequest;
import org.example.smartreview.module.knowledge.entity.KnowledgeItem;
import org.example.smartreview.module.knowledge.mapper.KnowledgeItemMapper;
import org.example.smartreview.module.knowledge.service.KnowledgeExcelService;
import org.example.smartreview.module.knowledge.service.KnowledgeItemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class KnowledgeItemServiceTests {

    @Mock
    private KnowledgeItemMapper knowledgeItemMapper;

    @Mock
    private FileResourceService fileResourceService;

    @Mock
    private KnowledgeExcelService knowledgeExcelService;

    @Mock
    private FilePreviewImageService filePreviewImageService;

    private KnowledgeItemService service;

    @BeforeEach
    void setUp() {
        service = new KnowledgeItemService(
                fileResourceService,
                knowledgeExcelService,
                filePreviewImageService,
                "target/test-uploads/knowledge-service"
        );
        ReflectionTestUtils.setField(service, "baseMapper", knowledgeItemMapper);
    }

    @Test
    void importItemsDoesNotFallbackToFileIdWhenKnowledgeItemIdIsMissing() {
        KnowledgeImportRow row = importRow(null, 88L, completeRequest());
        when(knowledgeExcelService.parseImport(any())).thenReturn(List.of(row));

        KnowledgeImportResult result = service.importItems(excelFile());

        assertThat(result.getSuccessCount()).isZero();
        assertThat(result.getFailureCount()).isEqualTo(1);
        assertThat(result.getMessages()).contains("第2行：知识条目ID不能为空");
        verify(knowledgeItemMapper, never()).selectOne(any(Wrapper.class));
        verify(knowledgeItemMapper, never()).updateById(any(KnowledgeItem.class));
    }

    @Test
    void importItemsDoesNotFallbackToFileIdWhenKnowledgeItemIdDoesNotExist() {
        KnowledgeImportRow row = importRow(99L, 88L, completeRequest());
        when(knowledgeExcelService.parseImport(any())).thenReturn(List.of(row));
        when(knowledgeItemMapper.selectById(99L)).thenReturn(null);

        KnowledgeImportResult result = service.importItems(excelFile());

        assertThat(result.getSuccessCount()).isZero();
        assertThat(result.getFailureCount()).isEqualTo(1);
        assertThat(result.getMessages()).contains("第2行：知识条目ID不存在");
        verify(knowledgeItemMapper, never()).selectOne(any(Wrapper.class));
        verify(knowledgeItemMapper, never()).updateById(any(KnowledgeItem.class));
    }

    @Test
    void importItemsRejectsEnabledRowsWhenRequiredMetadataIsIncomplete() {
        KnowledgeItem existing = existingItem();
        existing.setDrawingCode(null);
        KnowledgeItemRequest request = completeRequest();
        request.setDrawingCode("");
        request.setStatus(1);
        KnowledgeImportRow row = importRow(10L, null, request);
        when(knowledgeExcelService.parseImport(any())).thenReturn(List.of(row));
        when(knowledgeItemMapper.selectById(10L)).thenReturn(existing);

        KnowledgeImportResult result = service.importItems(excelFile());

        assertThat(result.getSuccessCount()).isZero();
        assertThat(result.getMessages()).contains("第2行：必填信息未完善，无法启用");
        verify(knowledgeItemMapper, never()).updateById(any(KnowledgeItem.class));
    }

    @Test
    void importItemsRejectsChineseKeywords() {
        KnowledgeItemRequest request = completeRequest();
        request.setKeywords("drawing，图纸");
        KnowledgeImportRow row = importRow(10L, null, request);
        when(knowledgeExcelService.parseImport(any())).thenReturn(List.of(row));
        when(knowledgeItemMapper.selectById(10L)).thenReturn(existingItem());

        KnowledgeImportResult result = service.importItems(excelFile());

        assertThat(result.getSuccessCount()).isZero();
        assertThat(result.getMessages()).contains("第2行：关键词格式错误");
        verify(knowledgeItemMapper, never()).updateById(any(KnowledgeItem.class));
    }

    @Test
    void batchUploadFilesStoresFileButDoesNotCreateKnowledgeItemsBeforeSave() {
        doAnswer(invocation -> {
            FileResource resource = invocation.getArgument(0);
            resource.setId(88L);
            return true;
        }).when(fileResourceService).save(any(FileResource.class));

        MockMultipartFile file = new MockMultipartFile(
                "files",
                "DRW-001.pdf",
                "application/pdf",
                "pdf".getBytes()
        );

        List<KnowledgeFileUploadResult> results = service.batchUploadFiles("drawing", new MockMultipartFile[] {file});

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getStatus()).isEqualTo("上传成功");
        assertThat(results.get(0).getFileId()).isEqualTo(88L);
        assertThat(results.get(0).getKnowledgeItemId()).isNull();
        verify(knowledgeItemMapper, never()).insert(any(KnowledgeItem.class));
    }

    @Test
    void batchUploadFilesRejectsUnsupportedFileFormatsBeforeStorage() {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "script.exe",
                "application/octet-stream",
                "binary".getBytes()
        );

        List<KnowledgeFileUploadResult> results = service.batchUploadFiles("drawing", new MockMultipartFile[] {file});

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getStatus()).isEqualTo("上传失败");
        assertThat(results.get(0).getMessage()).isEqualTo("文件格式不支持");
        verify(fileResourceService, never()).save(any(FileResource.class));
        verify(knowledgeItemMapper, never()).insert(any(KnowledgeItem.class));
    }

    @Test
    void saveBatchUploadedFilesCreatesDisabledKnowledgeItemsForSuccessfulFiles() {
        KnowledgeFileUploadResult uploaded = KnowledgeFileUploadResult.success("DRW-001.pdf", "pdf", 3L, 88L, null);
        when(knowledgeItemMapper.insert(org.mockito.ArgumentMatchers.<KnowledgeItem>any())).thenAnswer(invocation -> {
            KnowledgeItem item = invocation.getArgument(0);
            item.setId(10L);
            return 1;
        });

        KnowledgeImportResult result = service.saveBatchUploadedFiles("drawing", List.of(uploaded));

        assertThat(result.getSuccessCount()).isEqualTo(1);
        verify(knowledgeItemMapper).insert(org.mockito.ArgumentMatchers.<KnowledgeItem>argThat(item ->
                item.getFileId().equals(88L)
                        && item.getKnowledgeType().equals("drawing")
                        && item.getTitle().equals("DRW-001")
                        && item.getStatus().equals(0)
        ));
    }

    private KnowledgeImportRow importRow(Long itemId, Long fileId, KnowledgeItemRequest request) {
        KnowledgeImportRow row = new KnowledgeImportRow();
        row.setRowNumber(2);
        row.setKnowledgeItemId(itemId);
        row.setFileId(fileId);
        row.setFileName("DRW-001.pdf");
        row.setRequest(request);
        return row;
    }

    private KnowledgeItemRequest completeRequest() {
        KnowledgeItemRequest request = new KnowledgeItemRequest();
        request.setKnowledgeType("drawing");
        request.setTitle("DRW-001");
        request.setDrawingCode("DRW-001");
        request.setVersion("A");
        request.setKeywords("drawing,structure");
        request.setStatus(1);
        return request;
    }

    private KnowledgeItem existingItem() {
        KnowledgeItem item = new KnowledgeItem();
        item.setId(10L);
        item.setKnowledgeType("drawing");
        item.setTitle("Old");
        item.setDrawingCode("OLD");
        item.setVersion("A");
        item.setKeywords("old");
        item.setStatus(0);
        return item;
    }

    private MockMultipartFile excelFile() {
        return new MockMultipartFile(
                "file",
                "knowledge-items.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "xlsx".getBytes()
        );
    }
}
