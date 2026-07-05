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
        currentUser();
        return Result.success(dictService.listItemsByTypeCode("prompt_kc"));
    }

    @GetMapping("/professional-templates")
    public Result<List<SysDictItem>> professionalTemplates() {
        currentUser();
        return Result.success(dictService.listItemsByTypeCode("prompt_zy"));
    }

    @PostMapping("/search")
    public Result<DrawingSearchResponse> search(@Valid @RequestBody DrawingSearchRequest request) {
        SysUser user = currentUser();
        return Result.success(drawingSearchService.search(user.getId(), request));
    }

    @GetMapping("/history")
    public Result<List<SearchHistoryItem>> history(@ModelAttribute SearchHistoryQuery query) {
        SysUser user = currentUser();
        return Result.success(searchHistoryService.listHistory(user.getId(), query));
    }

    @GetMapping("/history/{taskId}/results")
    public Result<DrawingSearchResponse> historyResults(@PathVariable Long taskId) {
        SysUser user = currentUser();
        return Result.success(drawingSearchService.resultsByTask(user.getId(), taskId));
    }

    @GetMapping("/favorites")
    public Result<List<DrawingSearchResultItem>> favorites() {
        SysUser user = currentUser();
        return Result.success(drawingSearchService.listFavorites(user.getId()));
    }

    @PostMapping("/favorites/{knowledgeItemId}/toggle")
    public Result<Boolean> toggleFavorite(@PathVariable Long knowledgeItemId) {
        SysUser user = currentUser();
        return Result.success(drawingSearchService.toggleFavorite(user.getId(), knowledgeItemId));
    }

    @GetMapping("/items/{knowledgeItemId}")
    public Result<DrawingDetailResponse> detail(@PathVariable Long knowledgeItemId) {
        SysUser user = currentUser();
        return Result.success(drawingSearchService.detail(user.getId(), knowledgeItemId));
    }

    @GetMapping("/items/{knowledgeItemId}/download")
    public ResponseEntity<?> download(@PathVariable Long knowledgeItemId) {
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
        SysUser user = currentUser();
        return Result.success(drawingSearchService.submitProfessionalQa(user.getId(), knowledgeItemId, request));
    }

    @GetMapping("/items/{knowledgeItemId}/qa/history")
    public Result<List<DrawingQaHistoryItem>> professionalQaHistory(@PathVariable Long knowledgeItemId) {
        SysUser user = currentUser();
        return Result.success(drawingSearchService.listProfessionalQaHistory(user.getId(), knowledgeItemId));
    }

    @GetMapping("/qa/{taskId}")
    public Result<DrawingQaResponse> professionalQa(@PathVariable Long taskId) {
        SysUser user = currentUser();
        return Result.success(drawingSearchService.getProfessionalQa(user.getId(), taskId));
    }

    private SysUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication == null ? null : authentication.getName();
        SysUser user = userService.getUserByUsername(username);
        if (user == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }
}
