package org.example.smartreview.module.system.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.result.Result;
import org.example.smartreview.module.system.dto.DictItemRequest;
import org.example.smartreview.module.system.dto.DictTypeRequest;
import org.example.smartreview.module.system.dto.PageResult;
import org.example.smartreview.module.system.entity.SysDictItem;
import org.example.smartreview.module.system.entity.SysDictType;
import org.example.smartreview.module.system.service.SysDictService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 中文注释：SysDictController 属于系统管理与权限模块，对外暴露 HTTP 接口，负责参数接收、登录态读取和服务层调用编排。
 */
@RestController
@RequestMapping("/api/system/dicts")
@RequiredArgsConstructor
public class SysDictController {

    private final SysDictService dictService;

    @GetMapping("/types")
    public Result<PageResult<SysDictType>> listTypes(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String dictCode,
            @RequestParam(required = false) String dictName,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize
    ) {
        // 中文注释：字典类型列表兼容 keyword、dictCode、dictName 三种查询入口，是为了同时满足旧前端和新筛选表单。
        return Result.success(dictService.pageTypes(keyword, dictCode, dictName, pageNo, pageSize));
    }

    @PostMapping("/types")
    public Result<SysDictType> createType(@Valid @RequestBody DictTypeRequest request) {
        // 中文注释：新增字典类型需要校验编码唯一性和默认状态，所以统一调用 Service 封装落库规则。
        return Result.success(dictService.createType(request));
    }

    @PostMapping("/types/{parentId}/children")
    public Result<SysDictType> createChildType(@PathVariable Long parentId, @Valid @RequestBody DictTypeRequest request) {
        // 中文注释：子字典类型必须绑定有效父级，父级校验和 parentId 回填由 Service 完成，避免 Controller 拼业务对象。
        return Result.success(dictService.createChildType(parentId, request));
    }

    @PutMapping("/types/{id}")
    public Result<SysDictType> updateType(@PathVariable Long id, @Valid @RequestBody DictTypeRequest request) {
        // 中文注释：更新类型以 URL 中的 id 定位记录，Service 再处理字段覆盖，保证接口语义清晰。
        return Result.success(dictService.updateType(id, request));
    }

    @DeleteMapping("/types/{id}")
    public Result<Boolean> deleteType(@PathVariable Long id) {
        // 中文注释：删除字典类型会连带清理字典项和子类型关系，这种级联规则必须集中放在 Service 中执行。
        return Result.success(dictService.removeType(id));
    }

    @GetMapping("/items")
    public Result<List<SysDictItem>> listItems(@RequestParam(required = false) Long dictTypeId) {
        // 中文注释：字典项可按类型筛选，也可返回全部，用于后台维护页复用同一个查询接口。
        return Result.success(dictService.listItems(dictTypeId));
    }

    @GetMapping("/items/by-type/{dictCode}")
    public Result<List<SysDictItem>> listItemsByTypeCode(@PathVariable String dictCode) {
        // 中文注释：业务表单通常只知道字典编码而不知道类型 id，所以提供按 dictCode 查询的轻量接口。
        return Result.success(dictService.listItemsByTypeCode(dictCode));
    }

    @PostMapping("/items")
    public Result<SysDictItem> createItem(@Valid @RequestBody DictItemRequest request) {
        // 中文注释：新增字典项要确认所属类型存在，并补齐默认状态、排序等字段，因此委托 Service 处理。
        return Result.success(dictService.createItem(request));
    }

    @PutMapping("/items/{id}")
    public Result<SysDictItem> updateItem(@PathVariable Long id, @Valid @RequestBody DictItemRequest request) {
        // 中文注释：字典项更新只允许修改指定 id 的记录，业务字段覆盖和所属类型校验交给 Service。
        return Result.success(dictService.updateItem(id, request));
    }

    @DeleteMapping("/items/{id}")
    public Result<Boolean> deleteItem(@PathVariable Long id) {
        // 中文注释：字典项删除是独立维护动作，不影响字典类型本身，所以单独暴露 item 级删除接口。
        return Result.success(dictService.removeItem(id));
    }
}
