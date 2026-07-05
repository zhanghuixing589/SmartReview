package org.example.smartreview.module.search;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.example.smartreview.common.config.JwtAuthenticationFilter;
import org.example.smartreview.common.config.JacksonConfig;
import org.example.smartreview.common.config.SecurityConfig;
import org.example.smartreview.common.utils.JwtUtils;
import org.example.smartreview.common.utils.MemoryTokenBlacklist;
import org.example.smartreview.module.search.controller.DrawingSearchController;
import org.example.smartreview.module.search.dto.DrawingDetailResponse;
import org.example.smartreview.module.search.dto.DrawingQaHistoryItem;
import org.example.smartreview.module.search.dto.DrawingQaRequest;
import org.example.smartreview.module.search.dto.DrawingQaResponse;
import org.example.smartreview.module.search.dto.DrawingQaSubmitResponse;
import org.example.smartreview.module.search.dto.DrawingReferenceLocation;
import org.example.smartreview.module.search.dto.DrawingSearchResponse;
import org.example.smartreview.module.search.dto.DrawingSearchResultItem;
import org.example.smartreview.module.search.dto.SearchHistoryItem;
import org.example.smartreview.module.search.service.DrawingSearchService;
import org.example.smartreview.module.search.service.SearchHistoryService;
import org.example.smartreview.module.system.entity.SysDictItem;
import org.example.smartreview.module.system.entity.SysUser;
import org.example.smartreview.module.system.service.SysDictService;
import org.example.smartreview.module.system.service.SysUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
        controllers = DrawingSearchController.class,
        properties = {
                "jwt.secret=smart-review-platform-test-secret-key",
                "jwt.expire=3600",
                "jwt.blacklist.enabled=false"
        }
)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtUtils.class, MemoryTokenBlacklist.class, JacksonConfig.class})
class DrawingSearchControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtils jwtUtils;

    @MockBean
    private DrawingSearchService drawingSearchService;

    @MockBean
    private SearchHistoryService searchHistoryService;

    @MockBean
    private SysDictService dictService;

    @MockBean
    private SysUserService userService;

    @Test
    void drawingSearchRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/drawing-search/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"queryText\":\"主泵冷却系统布置图\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUserCanLoadPromptTemplates() throws Exception {
        when(userService.getUserByUsername("engineer")).thenReturn(activeUser());
        SysDictItem template = new SysDictItem();
        template.setId(7L);
        template.setItemCode("pump-layout");
        template.setItemName("主泵相关图纸");
        template.setItemValue("查询主泵冷却系统相关图纸");
        when(dictService.listItemsByTypeCode("prompt_kc")).thenReturn(List.of(template));

        mockMvc.perform(get("/api/drawing-search/templates")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].itemCode").value("pump-layout"))
                .andExpect(jsonPath("$.data[0].itemValue").value("查询主泵冷却系统相关图纸"));
    }

    @Test
    void authenticatedUserCanSearchDrawings() throws Exception {
        when(userService.getUserByUsername("engineer")).thenReturn(activeUser());
        when(drawingSearchService.search(eq(5L), any()))
                .thenReturn(searchResponse(101L, "主泵冷却系统布置图"));

        mockMvc.perform(post("/api/drawing-search/search")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"queryText\":\"主泵冷却系统布置图\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.taskId").value("101"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].title").value("16号图纸"))
                .andExpect(jsonPath("$.data.records[0].relevanceScore").value(82.42))
                .andExpect(jsonPath("$.data.records[0].favorite").value(false))
                .andExpect(jsonPath("$.data.records[0].locations[0].pageNo").value(2));
    }

    @Test
    void authenticatedUserCanListAndReuseHistory() throws Exception {
        when(userService.getUserByUsername("engineer")).thenReturn(activeUser());
        when(searchHistoryService.listHistory(eq(5L), any()))
                .thenReturn(List.of(new SearchHistoryItem(9L, 101L, "主泵冷却系统布置图", "drawing_search", 3, null)));
        when(drawingSearchService.resultsByTask(eq(5L), eq(101L)))
                .thenReturn(searchResponse(101L, "主泵冷却系统布置图"));

        mockMvc.perform(get("/api/drawing-search/history")
                        .param("keyword", "主泵")
                        .param("period", "month")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].taskId").value("101"))
                .andExpect(jsonPath("$.data[0].queryText").value("主泵冷却系统布置图"));

        mockMvc.perform(get("/api/drawing-search/history/101/results")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.taskId").value("101"))
                .andExpect(jsonPath("$.data.queryText").value("主泵冷却系统布置图"));
    }

    @Test
    void authenticatedUserCanListAndToggleFavorites() throws Exception {
        when(userService.getUserByUsername("engineer")).thenReturn(activeUser());
        when(drawingSearchService.listFavorites(5L)).thenReturn(List.of(resultItem(true)));
        when(drawingSearchService.toggleFavorite(5L, 88L)).thenReturn(false);

        mockMvc.perform(get("/api/drawing-search/favorites")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].knowledgeItemId").value("88"))
                .andExpect(jsonPath("$.data[0].favorite").value(true));

        mockMvc.perform(post("/api/drawing-search/favorites/88/toggle")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(false));
    }

    @Test
    void authenticatedUserCanOpenDrawingDetail() throws Exception {
        when(userService.getUserByUsername("engineer")).thenReturn(activeUser());
        when(drawingSearchService.detail(5L, 88L)).thenReturn(new DrawingDetailResponse(
                88L,
                301L,
                "Cooling layout",
                "DRW-PUMP-016",
                "Pump cooling layout",
                "Cooling System",
                "CN-2026",
                "V1.0",
                null,
                "MEP",
                "Mechanical",
                "COOL",
                "Drawing library",
                "Design Institute",
                "pump,cooling",
                "Cooling pump drawing",
                "effective",
                "approved",
                true,
                List.of(new DrawingReferenceLocation("Page 2 pump area", 2, "10", "20", "120", "80", "pump area"))
        ));

        mockMvc.perform(get("/api/drawing-search/items/88")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.knowledgeItemId").value("88"))
                .andExpect(jsonPath("$.data.fileId").value("301"))
                .andExpect(jsonPath("$.data.title").value("Cooling layout"))
                .andExpect(jsonPath("$.data.previewAvailable").value(true))
                .andExpect(jsonPath("$.data.locations[0].pageNo").value(2));
    }

    @Test
    void authenticatedUserCanLoadProfessionalPromptTemplates() throws Exception {
        when(userService.getUserByUsername("engineer")).thenReturn(activeUser());
        SysDictItem template = new SysDictItem();
        template.setItemCode("risk-check");
        template.setItemName("Risk check");
        template.setItemValue("Analyze drawing professional risks.");
        when(dictService.listItemsByTypeCode("prompt_zy")).thenReturn(List.of(template));

        mockMvc.perform(get("/api/drawing-search/professional-templates")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].itemCode").value("risk-check"))
                .andExpect(jsonPath("$.data[0].itemValue").value("Analyze drawing professional risks."));
    }

    @Test
    void authenticatedUserCanSubmitAndPollProfessionalQa() throws Exception {
        when(userService.getUserByUsername("engineer")).thenReturn(activeUser());
        when(drawingSearchService.submitProfessionalQa(eq(5L), eq(88L), any(DrawingQaRequest.class)))
                .thenReturn(new DrawingQaSubmitResponse(701L, 801L, "processing"));
        when(drawingSearchService.getProfessionalQa(5L, 701L))
                .thenReturn(new DrawingQaResponse(
                        701L,
                        801L,
                        88L,
                        "success",
                        "The pump layout is consistent with the cooling system.",
                        List.of(new DrawingReferenceLocation("Open page 1", 1, "5", "6", "70", "30", "cooling pump")),
                        null
                ));

        mockMvc.perform(post("/api/drawing-search/items/88/qa")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Check the cooling pump layout.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.taskId").value("701"))
                .andExpect(jsonPath("$.data.qaRecordId").value("801"))
                .andExpect(jsonPath("$.data.status").value("processing"));

        mockMvc.perform(get("/api/drawing-search/qa/701")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("success"))
                .andExpect(jsonPath("$.data.answer").value("The pump layout is consistent with the cooling system."))
                .andExpect(jsonPath("$.data.locations[0].pageNo").value(1));
    }

    @Test
    void authenticatedUserCanLoadProfessionalQaHistoryForCurrentDrawing() throws Exception {
        when(userService.getUserByUsername("engineer")).thenReturn(activeUser());
        when(drawingSearchService.listProfessionalQaHistory(5L, 88L))
                .thenReturn(List.of(new DrawingQaHistoryItem(
                        701L,
                        801L,
                        88L,
                        "success",
                        "What is the publication date?",
                        "The publication date is 1900-01-01.",
                        List.of(new DrawingReferenceLocation("Open page 1", 1, "5", "6", "70", "30", "date")),
                        null,
                        OffsetDateTime.parse("2026-07-02T09:15:00+08:00")
                )));

        mockMvc.perform(get("/api/drawing-search/items/88/qa/history")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].taskId").value("701"))
                .andExpect(jsonPath("$.data[0].qaRecordId").value("801"))
                .andExpect(jsonPath("$.data[0].knowledgeItemId").value("88"))
                .andExpect(jsonPath("$.data[0].question").value("What is the publication date?"))
                .andExpect(jsonPath("$.data[0].answer").value("The publication date is 1900-01-01."))
                .andExpect(jsonPath("$.data[0].locations[0].pageNo").value(1))
                .andExpect(jsonPath("$.data[0].createdAt").value("2026-07-02T09:15:00+08:00"));
    }

    @Test
    void invalidProfessionalQaHistoryPathIdReturnsBadRequest() throws Exception {
        when(userService.getUserByUsername("engineer")).thenReturn(activeUser());

        mockMvc.perform(get("/api/drawing-search/items/undefined/qa/history")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("请求参数错误"));
    }

    private DrawingSearchResponse searchResponse(Long taskId, String queryText) {
        return new DrawingSearchResponse(taskId, queryText, 1, 36L, List.of(resultItem(false)));
    }

    private DrawingSearchResultItem resultItem(boolean favorite) {
        return new DrawingSearchResultItem(
                501L,
                88L,
                "16号图纸",
                "DRW-PUMP-016",
                "16号图纸",
                "Cooling System",
                "V1.0",
                "MEP",
                new BigDecimal("82.42"),
                1,
                favorite,
                List.of(new DrawingReferenceLocation("Open page 2", 2, "10", "20", "120", "80", "pump area"))
        );
    }

    private SysUser activeUser() {
        SysUser user = new SysUser();
        user.setId(5L);
        user.setUsername("engineer");
        user.setRealName("陈工");
        user.setRoleCode("user");
        user.setStatus(1);
        return user;
    }

    private String bearerToken() {
        return "Bearer " + jwtUtils.generateToken(5L, "engineer");
    }
}
