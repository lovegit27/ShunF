package com.shunlu.controller;

import com.shunlu.common.Result;
import com.shunlu.dto.AuthResp;
import com.shunlu.dto.LoginReq;
import com.shunlu.dto.ProfileReq;
import com.shunlu.dto.RegisterReq;
import com.shunlu.entity.User;
import com.shunlu.service.AuthService;
import com.shunlu.service.SocialService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SocialService socialService;

    public AuthController(AuthService authService,
                          SocialService socialService) {
        this.authService = authService;
        this.socialService = socialService;
    }

    @PostMapping("/register")
    public Result<AuthResp> register(@Valid @RequestBody RegisterReq req) {
        return Result.ok(authService.register(req));
    }

    @PostMapping("/login")
    public Result<AuthResp> login(@Valid @RequestBody LoginReq req) {
        return Result.ok(authService.login(req));
    }

    @GetMapping("/me")
    public Result<User> me(@RequestAttribute("uid") Long uid) {
        return Result.ok(authService.me(uid));
    }

    /** 改资料：兴趣标签（≤5）、标签可见性、一句话简介、昵称 */
    @PostMapping("/profile")
    public Result<User> updateProfile(@RequestAttribute("uid") Long uid, @Valid @RequestBody ProfileReq req) {
        return Result.ok(socialService.updateProfile(uid, req));
    }
}
