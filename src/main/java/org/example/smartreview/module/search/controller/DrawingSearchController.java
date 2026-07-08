package org.example.smartreview.module.search.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.exception.BizException;
import org.example.smartreview.common.result.Result;
import org.example.smartreview.common.result.ResultCode;
import org.example.smartreview.module.knowledge.dto.KnowledgePreviewResource;
import org.example.smartreview.module.search.dto.DrawingDetailResponse;
import org.example.smartreview.module.search.dto.DrawingQaHistoryItem;
import org.example.smartreview.module.search.dto.DrawingQaRequest;
import org.example.smartreview.module.search.dto.DrawingQaResponse;
import org.example.smartreview.module.search.dto.DrawingQaSubmitResponse;
import org.example.smartreview.module.search.dto.DrawingSearchRequest;
import org.example.smartreview.module.search.dto.DrawingSearchResponse;
import org.example.smartreview.module.search.dto.DrawingSearchResultItem;
import org.example.smartreview.module.search.dto.SearchHistoryItem;
import org.example.smartreview.module.search.dto.SearchHistoryQuery;
import org.example.smartreview.module.search.service.DrawingSearchService;
import org.example.smartreview.module.search.service.SearchHistoryService;
import org.example.smartreview.module.system.entity.SysDictItem;
import org.example.smartreview.module.system.entity.SysUser;
import org.example.smartreview.module.system.service.SysDictService;
import org.example.smartreview.module.system.service.SysUserService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 中文注释：DrawingSearchController 属于图纸智能快查与专业问答模块，对外暴露 HTTP 接口，负责参数接收、登录态读取和服务层调用编排。 该模块会衔接检索、问答和定位引用，需要明确前后端约定及 AI 结果可信边界。
 */
@RestController
@RequestMapping("/api/drawing-search")
@RequiredArgsConstructor
public class DrawingSearchController {

    private final DrawingSearchService drawingSearchService;
    private final SearchHistoryService searchHistoryService;
    private final SysDictService dictService;
    private final SysUserService userService;

    @GetMapping("/templates")
    public Result<List<SysDictItem>> templates() {
        // 中文注释：模板属于登录后业务能力，先确认当前用户，避免匿名访问业务提示词配置。
        currentUser();
        return Result.success(dictService.listItemsByTypeCode("prompt_kc"));
    }

    @GetMapping("/professional-templates")
    public Result<List<SysDictItem>> professionalTemplates() {
        // 中文注释：专业问答模板单独读取 prompt_zy，避免和快查模板混用。
        currentUser();
        return Result.success(dictService.listItemsByTypeCode("prompt_zy"));
    }

    @PostMapping("/search")
    public Result<DrawingSearchResponse> search(@Valid @RequestBody DrawingSearchRequest request) {
        // 中文注释：搜索必须绑定当前用户，后续历史记录和收藏状态都依赖 userId。
        SysUser user = currentUser();
        return Result.success(drawingSearchService.search(user.getId(), request));
    }

    @GetMapping("/history")
    public Result<List<SearchHistoryItem>> history(@ModelAttribute SearchHistoryQuery query) {
        // 中文注释：历史记录按当前用户隔离，避免前端通过查询参数读取其他用户历史。
        SysUser user = currentUser();
        return Result.success(searchHistoryService.listHistory(user.getId(), query));
    }

    @GetMapping("/history/{taskId}/results")
    public Result<DrawingSearchResponse> historyResults(@PathVariable Long taskId) {
        // 中文注释：历史引用按 taskId 取当时结果，服务层会再次校验任务归属。
        SysUser user = currentUser();
        return Result.success(drawingSearchService.resultsByTask(user.getId(), taskId));
    }

    @GetMapping("/favorites")
    public Result<List<DrawingSearchResultItem>> favorites() {
        // 中文注释：收藏列表是用户私有数据，因此必须使用当前登录用户 ID 查询。
        SysUser user = currentUser();
        return Result.success(drawingSearchService.listFavorites(user.getId()));
    }

    @PostMapping("/favorites/{knowledgeItemId}/toggle")
    public Result<Boolean> toggleFavorite(@PathVariable Long knowledgeItemId) {
        // 中文注释：收藏切换按知识条目 ID 操作，但归属关系由当前用户决定。
        SysUser user = currentUser();
        return Result.success(drawingSearchService.toggleFavorite(user.getId(), knowledgeItemId));
    }

    @GetMapping("/items/{knowledgeItemId}")
    public Result<DrawingDetailResponse> detail(@PathVariable Long knowledgeItemId) {
        // 中文注释：详情页需要当前用户信息，是为了返回该图纸对当前用户的收藏等状态。
        SysUser user = currentUser();
        return Result.success(drawingSearchService.detail(user.getId(), knowledgeItemId));
    }

    @GetMapping("/items/{knowledgeItemId}/download")
    public ResponseEntity<?> download(@PathVariable Long knowledgeItemId) {
        // 中文注释：下载原始图纸前先通过业务服务校验图纸存在和文件路径安全。
        SysUser user = currentUser();
        KnowledgePreviewResource resource = drawingSearchService.downloadOriginal(user.getId(), knowledgeItemId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(resource.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(resource.getFileName())
                        .build()
                        .toString())
                .body(resource.getResource());
    }

    @PostMapping("/items/{knowledgeItemId}/qa")
    public Result<DrawingQaSubmitResponse> submitProfessionalQa(
            @PathVariable Long knowledgeItemId,
            @Valid @RequestBody DrawingQaRequest request
    ) {
        // 中文注释：提交专业问答只创建任务并返回 taskId，真实 DeepSeek 调用由服务层异步执行。
        SysUser user = currentUser();
        return Result.success(drawingSearchService.submitProfessionalQa(user.getId(), knowledgeItemId, request));
    }

    @GetMapping("/items/{knowledgeItemId}/qa/history")
    public Result<List<DrawingQaHistoryItem>> professionalQaHistory(@PathVariable Long knowledgeItemId) {
        // 中文注释：问答历史按图纸和当前用户过滤，避免不同用户的问题互相可见。
        SysUser user = currentUser();
        return Result.success(drawingSearchService.listProfessionalQaHistory(user.getId(), knowledgeItemId));
    }

    @GetMapping("/qa/{taskId}")
    public Result<DrawingQaResponse> professionalQa(@PathVariable Long taskId) {
        // 中文注释：轮询问答结果只传 taskId，服务层会校验该任务是否属于当前用户。
        SysUser user = currentUser();
        return Result.success(drawingSearchService.getProfessionalQa(user.getId(), taskId));
    }

    private SysUser currentUser() {
        // 中文注释：统一从 SecurityContext 取用户名，避免每个接口重复写登录态解析逻辑。
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication == null ? null : authentication.getName();
        SysUser user = userService.getUserByUsername(username);
        if (user == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }
}
