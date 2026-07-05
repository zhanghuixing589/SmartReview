package org.example.smartreview.module.knowledge;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import org.example.smartreview.module.file.entity.FileResource;
import org.example.smartreview.common.config.JwtAuthenticationFilter;
import org.example.smartreview.common.config.JacksonConfig;
import org.example.smartreview.common.config.SecurityConfig;
import org.example.smartreview.common.utils.JwtUtils;
import org.example.smartreview.common.utils.MemoryTokenBlacklist;
import org.example.smartreview.module.knowledge.controller.KnowledgeItemController;
import org.example.smartreview.module.knowledge.dto.KnowledgeFileUploadResult;
import org.example.smartreview.module.knowledge.dto.KnowledgeImportResult;
import org.example.smartreview.module.knowledge.dto.KnowledgeItemRequest;
import org.example.smartreview.module.knowledge.dto.KnowledgePreviewResource;
import org.example.smartreview.module.knowledge.entity.KnowledgeItem;
import org.example.smartreview.module.knowledge.service.KnowledgeItemService;
import org.example.smartreview.module.system.dto.PageResult;
import org.example.smartreview.module.system.entity.SysUser;
import org.example.smartreview.module.system.service.SysUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
        controllers = KnowledgeItemController.class,
        properties = {
                "jwt.secret=smart-review-platform-test-secret-key",
                "jwt.expire=3600",
                "jwt.blacklist.enabled=false"
        }
)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtUtils.class, MemoryTokenBlacklist.class, JacksonConfig.class})
class KnowledgeItemControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtils jwtUtils;

    @MockBean
    private KnowledgeItemService knowledgeItemService;

    @MockBean
    private SysUserService userService;

    @Test
    void knowledgeEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/knowledge/items"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUserCanListKnowledgeItems() throws Exception {
        when(userService.getUserByUsername("admin")).thenReturn(activeUser());
        KnowledgeItem item = item();
        item.setId(2072161584466464770L);
        when(knowledgeItemService.pageItems(eq("drawing"), eq("P-100"), any(), any(), eq(1L), eq(10L)))
                .thenReturn(new PageResult<>(1, List.of(item)));

        mockMvc.perform(get("/api/knowledge/items")
                        .param("knowledgeType", "drawing")
                        .param("keyword", "P-100")
                        .param("pageNo", "1")
                        .param("pageSize", "10")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value("2072161584466464770"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"id\":\"2072161584466464770\"")))
                .andExpect(jsonPath("$.data.records[0].title").value("循环水系统图"));
    }

    @Test
    void authenticatedUserCanCreateUpdateAndDeleteKnowledgeItem() throws Exception {
        when(userService.getUserByUsername("admin")).thenReturn(activeUser());
        KnowledgeItem item = item();
        when(knowledgeItemService.createItem(any(KnowledgeItemRequest.class))).thenReturn(item);
        when(knowledgeItemService.updateItem(eq(10L), any(KnowledgeItemRequest.class))).thenReturn(item);
        when(knowledgeItemService.removeItem(10L)).thenReturn(true);

        String payload = """
                {
                  "knowledgeType": "drawing",
                  "title": "循环水系统图",
                  "drawingCode": "P-100",
                  "version": "A",
                  "publishDate": "2026-06-01",
                  "professionalCode": "HY",
                  "author": "张工",
                  "status": 1
                }
                """;

        mockMvc.perform(post("/api/knowledge/items")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.drawingCode").value("P-100"));

        mockMvc.perform(put("/api/knowledge/items/10")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("循环水系统图"));

        mockMvc.perform(delete("/api/knowledge/items/10")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));
    }

    @Test
    void authenticatedUserCanUploadFileForKnowledgeItem() throws Exception {
        when(userService.getUserByUsername("admin")).thenReturn(activeUser());
        FileResource fileResource = new FileResource();
        fileResource.setId(88L);
        fileResource.setOriginalName("循环水系统图.pdf");
        fileResource.setFileName("stored.pdf");
        fileResource.setUploadStatus("completed");
        fileResource.setUploadProgress(100);
        when(knowledgeItemService.uploadItemFile(eq(10L), any())).thenReturn(fileResource);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "循环水系统图.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "pdf".getBytes()
        );

        mockMvc.perform(multipart("/api/knowledge/items/10/file")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value("88"))
                .andExpect(jsonPath("$.data.originalName").value("循环水系统图.pdf"));

        verify(knowledgeItemService).uploadItemFile(eq(10L), any());
    }

    @Test
    void authenticatedUserCanExportKnowledgeItems() throws Exception {
        when(userService.getUserByUsername("admin")).thenReturn(activeUser());
        when(knowledgeItemService.exportItems(eq("drawing"), eq("循环水"), any(), any()))
                .thenReturn(new byte[] {1, 2, 3});

        mockMvc.perform(get("/api/knowledge/items/export")
                        .param("knowledgeType", "drawing")
                        .param("keyword", "循环水")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"knowledge-items.xlsx\""))
                .andExpect(content().bytes(new byte[] {1, 2, 3}));
    }

    @Test
    void authenticatedUserCanImportKnowledgeItemMetadata() throws Exception {
        when(userService.getUserByUsername("admin")).thenReturn(activeUser());
        when(knowledgeItemService.importItems(any()))
                .thenReturn(KnowledgeImportResult.of(2, 1, List.of("第4行：未找到匹配条目")));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "knowledge-items.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "xlsx".getBytes()
        );

        mockMvc.perform(multipart("/api/knowledge/items/import")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.successCount").value(2))
                .andExpect(jsonPath("$.data.failureCount").value(1))
                .andExpect(jsonPath("$.data.messages[0]").value("第4行：未找到匹配条目"));
    }

    @Test
    void authenticatedUserCanBatchUploadKnowledgeFiles() throws Exception {
        when(userService.getUserByUsername("admin")).thenReturn(activeUser());
        when(knowledgeItemService.batchUploadFiles(eq("drawing"), any()))
                .thenReturn(List.of(
                        KnowledgeFileUploadResult.success("循环水系统图.pdf", "pdf", 3L, 88L, 10L),
                        KnowledgeFileUploadResult.failure("坏文件.dwg", "dwg", "文件上传失败")
                ));

        MockMultipartFile first = new MockMultipartFile(
                "files",
                "循环水系统图.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "pdf".getBytes()
        );
        MockMultipartFile second = new MockMultipartFile(
                "files",
                "坏文件.dwg",
                MediaType.APPLICATION_OCTET_STREAM_VALUE,
                "dwg".getBytes()
        );

        mockMvc.perform(multipart("/api/knowledge/items/batch-files")
                        .file(first)
                        .file(second)
                        .param("knowledgeType", "drawing")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("上传成功"))
                .andExpect(jsonPath("$.data[0].knowledgeItemId").value("10"))
                .andExpect(jsonPath("$.data[1].status").value("上传失败"));
    }

    @Test
    void authenticatedUserCanSaveBatchUploadedKnowledgeFiles() throws Exception {
        when(userService.getUserByUsername("admin")).thenReturn(activeUser());
        when(knowledgeItemService.saveBatchUploadedFiles(any(org.example.smartreview.module.knowledge.dto.KnowledgeBatchFileSaveRequest.class)))
                .thenReturn(KnowledgeImportResult.of(1, 0, List.of()));

        String payload = """
                {
                  "knowledgeType": "drawing",
                  "files": [
                    {
                      "fileName": "DRW-001.pdf",
                      "fileExt": "pdf",
                      "fileSize": 3,
                      "fileId": "88",
                      "status": "上传成功"
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/knowledge/items/batch-files/save")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.successCount").value(1))
                .andExpect(jsonPath("$.data.failureCount").value(0));
    }

    @Test
    void saveBatchUploadedKnowledgeFilesIgnoresDisplayOnlyUploadTime() throws Exception {
        when(userService.getUserByUsername("admin")).thenReturn(activeUser());
        when(knowledgeItemService.saveBatchUploadedFiles(any(org.example.smartreview.module.knowledge.dto.KnowledgeBatchFileSaveRequest.class)))
                .thenReturn(KnowledgeImportResult.of(1, 0, List.of()));

        String payload = """
                {
                  "knowledgeType": "drawing",
                  "files": [
                    {
                      "fileName": "DRW-001.pdf",
                      "fileExt": "pdf",
                      "fileSize": 3,
                      "fileId": "88",
                      "uploadTime": "2026-07-03 10:30:00",
                      "progress": 100,
                      "status": "上传成功"
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/knowledge/items/batch-files/save")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.successCount").value(1));
    }

    @Test
    void authenticatedUserCanPreviewKnowledgeFile() throws Exception {
        when(userService.getUserByUsername("admin")).thenReturn(activeUser());
        when(knowledgeItemService.previewItemFile(10L))
                .thenReturn(KnowledgePreviewResource.of(
                        "循环水系统图.pdf",
                        MediaType.APPLICATION_PDF_VALUE,
                        new ByteArrayResource("pdf".getBytes())
                ));

        mockMvc.perform(get("/api/knowledge/items/10/preview")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE))
                .andExpect(content().bytes("pdf".getBytes()));
    }

    @Test
    void authenticatedUserDownloadsKnowledgeItemAsExcel() throws Exception {
        when(userService.getUserByUsername("admin")).thenReturn(activeUser());
        when(knowledgeItemService.getRequiredItem(10L)).thenReturn(item());
        when(knowledgeItemService.downloadItemExcel(10L)).thenReturn(new byte[] {1, 2, 3});

        mockMvc.perform(get("/api/knowledge/items/10/download")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, startsWith("attachment;")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString(".xlsx")))
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(content().bytes(new byte[] {1, 2, 3}));
    }

    private KnowledgeItem item() {
        KnowledgeItem item = new KnowledgeItem();
        item.setId(10L);
        item.setKnowledgeType("drawing");
        item.setTitle("循环水系统图");
        item.setDrawingCode("P-100");
        item.setVersion("A");
        item.setPublishDate(LocalDate.of(2026, 6, 1));
        item.setProfessionalCode("HY");
        item.setAuthor("张工");
        item.setStatus(1);
        return item;
    }

    private SysUser activeUser() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRoleCode("admin");
        user.setStatus(1);
        return user;
    }

    private String bearerToken() {
        return "Bearer " + jwtUtils.generateToken(1L, "admin");
    }
}
