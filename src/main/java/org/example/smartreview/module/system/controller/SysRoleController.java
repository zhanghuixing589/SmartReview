package org.example.smartreview.module.system.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.result.Result;
import org.example.smartreview.module.system.dto.PageResult;
import org.example.smartreview.module.system.dto.RoleRequest;
import org.example.smartreview.module.system.entity.SysRole;
import org.example.smartreview.module.system.service.SysRoleService;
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
@RequestMapping("/api/system/roles")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleService roleService;

    @GetMapping
    public Result<PageResult<SysRole>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize
    ) {
        return Result.success(roleService.pageRoles(keyword, pageNo, pageSize));
    }

    @PostMapping
    public Result<SysRole> create(@Valid @RequestBody RoleRequest request) {
        return Result.success(roleService.createRole(request));
    }

    @PutMapping("/{id}")
    public Result<SysRole> update(@PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        return Result.success(roleService.updateRole(id, request));
    }

    @PutMapping("/{id}/status")
    public Result<SysRole> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        return Result.success(roleService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(roleService.removeById(id));
    }
}
