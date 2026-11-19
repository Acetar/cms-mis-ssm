package com.lab.cms.controller;

import com.lab.cms.aspect.LogOperation;
import com.lab.cms.common.Result;
import com.lab.cms.dto.ChangePasswordRequest;
import com.lab.cms.dto.LoginRequest;
import com.lab.cms.dto.RegisterRequest;
import com.lab.cms.service.AuthService;
import com.lab.cms.vo.LoginUserVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @LogOperation(module = "认证管理", operation = "自助注册")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return Result.ok();
    }

    @PostMapping("/login")
    @LogOperation(module = "认证管理", operation = "登录系统")
    public Result<LoginUserVO> login(@Valid @RequestBody LoginRequest request,
                                     HttpServletRequest servletRequest) {
        return Result.ok(authService.login(request, servletRequest));
    }

    @PostMapping("/logout")
    @LogOperation(module = "认证管理", operation = "退出登录")
    public Result<Void> logout(HttpServletRequest servletRequest) {
        authService.logout(servletRequest);
        return Result.ok();
    }

    @PutMapping("/password")
    @LogOperation(module = "认证管理", operation = "修改密码")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return Result.ok();
    }

    @GetMapping("/me")
    public Result<LoginUserVO> me() {
        return Result.ok(authService.current());
    }
}
