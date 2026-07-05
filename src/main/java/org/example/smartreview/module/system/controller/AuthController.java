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

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final SysUserService userService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(userService.login(request));
    }

    @PostMapping("/register")
    public Result<SysUser> register(@Valid @RequestBody UserRequest request) {
        return Result.success(userService.register(request));
    }

    @GetMapping("/me")
    public Result<CurrentUserResponse> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Result.fail(ResultCode.ERROR.getCode(), "用户未登录");
        }

        String username = authentication.getName();
        if (username == null || "anonymousUser".equals(username)) {
            return Result.fail(ResultCode.ERROR.getCode(), "用户未登录");
        }

        CurrentUserResponse user = userService.getCurrentUserProfile(username);
        if (user == null) {
            return Result.fail(ResultCode.ERROR.getCode(), "用户不存在");
        }
        return Result.success(user);
    }
}
