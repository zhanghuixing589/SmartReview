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
        return Result.success(dictService.pageTypes(keyword, dictCode, dictName, pageNo, pageSize));
    }

    @PostMapping("/types")
    public Result<SysDictType> createType(@Valid @RequestBody DictTypeRequest request) {
        return Result.success(dictService.createType(request));
    }

    @PostMapping("/types/{parentId}/children")
    public Result<SysDictType> createChildType(@PathVariable Long parentId, @Valid @RequestBody DictTypeRequest request) {
        return Result.success(dictService.createChildType(parentId, request));
    }

    @PutMapping("/types/{id}")
    public Result<SysDictType> updateType(@PathVariable Long id, @Valid @RequestBody DictTypeRequest request) {
        return Result.success(dictService.updateType(id, request));
    }

    @DeleteMapping("/types/{id}")
    public Result<Boolean> deleteType(@PathVariable Long id) {
        return Result.success(dictService.removeType(id));
    }

    @GetMapping("/items")
    public Result<List<SysDictItem>> listItems(@RequestParam(required = false) Long dictTypeId) {
        return Result.success(dictService.listItems(dictTypeId));
    }

    @GetMapping("/items/by-type/{dictCode}")
    public Result<List<SysDictItem>> listItemsByTypeCode(@PathVariable String dictCode) {
        return Result.success(dictService.listItemsByTypeCode(dictCode));
    }

    @PostMapping("/items")
    public Result<SysDictItem> createItem(@Valid @RequestBody DictItemRequest request) {
        return Result.success(dictService.createItem(request));
    }

    @PutMapping("/items/{id}")
    public Result<SysDictItem> updateItem(@PathVariable Long id, @Valid @RequestBody DictItemRequest request) {
        return Result.success(dictService.updateItem(id, request));
    }

    @DeleteMapping("/items/{id}")
    public Result<Boolean> deleteItem(@PathVariable Long id) {
        return Result.success(dictService.removeItem(id));
    }
}
