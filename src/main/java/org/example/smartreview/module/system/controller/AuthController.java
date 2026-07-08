package org.example.smartreview.module.system.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.result.Result;
import org.example.smartreview.common.result.ResultCode;
import org.example.smartreview.module.system.dto.CurrentUserResponse;
import org.example.smartreview.module.system.dto.LoginRequest;
import org.example.smartreview.module.system.dto.LoginResponse;
import org.example.smartreview.module.system.dto.UserRequest;
import org.example.smartreview.module.system.entity.SysUser;
import org.example.smartreview.module.system.service.SysUserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 中文注释：AuthController 属于系统管理与权限模块，对外暴露 HTTP 接口，负责参数接收、登录态读取和服务层调用编排。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final SysUserService userService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        // 中文注释：控制器只接收登录参数，密码校验和 token 生成交给服务层保持认证逻辑集中。
        return Result.success(userService.login(request));
    }

    @PostMapping("/register")
    public Result<SysUser> register(@Valid @RequestBody UserRequest request) {
        // 中文注释：注册入口复用用户服务，避免控制器直接处理密码加密和默认角色。
        return Result.success(userService.register(request));
    }

    @GetMapping("/me")
    public Result<CurrentUserResponse> getCurrentUser() {
        // 中文注释：当前用户必须从 Spring Security 上下文读取，不能相信前端传入的用户名或用户 ID。
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Result.fail(ResultCode.ERROR.getCode(), "用户未登录");
        }

        String username = authentication.getName();
        // 中文注释：anonymousUser 是未登录匿名身份，不能继续查询用户菜单和权限。
        if (username == null || "anonymousUser".equals(username)) {
            return Result.fail(ResultCode.ERROR.getCode(), "用户未登录");
        }

        // 中文注释：服务层负责按用户名组装角色、菜单和权限码，控制器只包装统一响应。
        CurrentUserResponse user = userService.getCurrentUserProfile(username);
        if (user == null) {
            return Result.fail(ResultCode.ERROR.getCode(), "用户不存在");
        }
        return Result.success(user);
    }
}
