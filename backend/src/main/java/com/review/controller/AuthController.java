package com.review.controller;

import com.review.common.LogOperation;
import com.review.common.ParamUtil;
import com.review.common.ParamUtil;
import com.review.common.R;
import com.review.service.AuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 认证与个人中心。登录接口在 WebConfig 里放行，其余需要 Bearer Token。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        return R.ok(authService.login(ParamUtil.str(body.get("username")), ParamUtil.str(body.get("password"))));
    }

    @PostMapping("/logout")
    public R<Void> logout(@RequestAttribute(value = "token", required = false) String token) {
        authService.logout(token);
        return R.ok();
    }

    @GetMapping("/profile")
    public R<Map<String, Object>> profile() {
        return R.ok(authService.profile());
    }

    @PutMapping("/profile")
    @LogOperation(module = "个人中心", action = "修改个人资料")
    public R<Void> updateProfile(@RequestBody Map<String, Object> body) {
        authService.updateProfile(body);
        return R.ok();
    }

    @PutMapping("/password")
    @LogOperation(module = "个人中心", action = "修改登录密码")
    public R<Void> updatePassword(@RequestBody Map<String, Object> body) {
        authService.updatePassword(ParamUtil.str(body.get("oldPassword")),
                ParamUtil.str(body.get("newPassword")));
        return R.ok();
    }

    @GetMapping("/menus")
    public R<List<Map<String, Object>>> menus() {
        return R.ok(authService.menus());
    }
}
