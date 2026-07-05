package org.example.smartreview.module.system.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.result.Result;
import org.example.smartreview.module.system.dto.PageResult;
import org.example.smartreview.module.system.dto.UserRequest;
import org.example.smartreview.module.system.entity.SysUser;
import org.example.smartreview.module.system.service.SysUserService;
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
@RequestMapping("/api/system/users")
@RequiredArgsConstructor
public class SysUserController {

    private final SysUserService userService;

    @GetMapping
    public Result<PageResult<SysUser>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize
    ) {
        return Result.success(userService.pageUsers(keyword, pageNo, pageSize));
    }

    @GetMapping("/{id}")
    public Result<SysUser> detail(@PathVariable Long id) {
        return Result.success(userService.getSafeById(id));
    }

    @PostMapping
    public Result<SysUser> create(@Valid @RequestBody UserRequest request) {
        return Result.success(userService.createUser(request));
    }

    @PutMapping("/{id}")
    public Result<SysUser> update(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        return Result.success(userService.updateUser(id, request));
    }

    @PutMapping("/{id}/status")
    public Result<SysUser> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        return Result.success(userService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(userService.deleteUser(id));
    }
}
