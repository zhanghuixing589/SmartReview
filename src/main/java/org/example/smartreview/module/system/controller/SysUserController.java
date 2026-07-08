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

/**
 * 中文注释：SysUserController 属于系统管理与权限模块，对外暴露 HTTP 接口，负责参数接收、登录态读取和服务层调用编排。
 */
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
        // 中文注释：用户列表只透传查询条件，筛选、分页和密码脱敏都放在服务层处理。
        return Result.success(userService.pageUsers(keyword, pageNo, pageSize));
    }

    @GetMapping("/{id}")
    public Result<SysUser> detail(@PathVariable Long id) {
        // 中文注释：详情接口调用安全查询方法，是为了保证返回前清空密码哈希。
        return Result.success(userService.getSafeById(id));
    }

    @PostMapping
    public Result<SysUser> create(@Valid @RequestBody UserRequest request) {
        // 中文注释：创建用户委托服务层，原因是服务层需要同时处理密码加密和角色绑定。
        return Result.success(userService.createUser(request));
    }

    @PutMapping("/{id}")
    public Result<SysUser> update(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        // 中文注释：更新入口保留 id 在路径中，避免请求体误改主键。
        return Result.success(userService.updateUser(id, request));
    }

    @PutMapping("/{id}/status")
    public Result<SysUser> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        // 中文注释：状态更新单独成接口，方便前端开关操作，不必提交完整用户表单。
        return Result.success(userService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        // 中文注释：删除是否允许由服务层根据业务引用判断，控制器不直接 removeById。
        return Result.success(userService.deleteUser(id));
    }
}
