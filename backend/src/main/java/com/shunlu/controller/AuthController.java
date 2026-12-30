package com.shunlu.controller;

import com.shunlu.common.Result;
import com.shunlu.common.TokenService;
import com.shunlu.dto.AuthResp;
import com.shunlu.dto.DormReq;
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

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SocialService socialService;
    private final TokenService tokenService;

    public AuthController(AuthService authService,
                          SocialService socialService,
                          TokenService tokenService) {
        this.authService = authService;
        this.socialService = socialService;
        this.tokenService = tokenService;
    }

    @PostMapping("/register")
    public Result<AuthResp> register(@Valid @RequestBody RegisterReq req) {
        return Result.ok(authService.register(req));
    }

    @PostMapping("/login")
    public Result<AuthResp> login(@Valid @RequestBody LoginReq req) {
        return Result.ok(authService.login(req));
    }

    @PostMapping("/dorm")
    public Result<User> updateDorm(@RequestAttribute("uid") Long uid, @Valid @RequestBody DormReq req) {
        return Result.ok(authService.updateDorm(uid, req.building(), req.room()));
    }

    @GetMapping("/me")
    public Result<User> me(@RequestAttribute("uid") Long uid) {
        return Result.ok(authService.me(uid));
    }

    /** 登出：服务端递增 token_version，旧 token 立即失效 */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestAttribute("uid") Long uid) {
        authService.logout(uid);
        return Result.ok();
    }

    /** 签发 WebSocket 握手用短期 ticket（60 秒），不复用 access token */
    @PostMapping("/ws-ticket")
    public Result<Map<String, Object>> wsTicket(@RequestAttribute("uid") Long uid) {
        String ticket = authService.createWsTicket(uid);
        return Result.ok(Map.of(
                "ticket", ticket,
                "expiresIn", tokenService.getWsTicketSeconds()));
    }

    /** 改资料：兴趣标签（≤5）、标签可见性、一句话简介、昵称 */
    @PostMapping("/profile")
    public Result<User> updateProfile(@RequestAttribute("uid") Long uid, @Valid @RequestBody ProfileReq req) {
        return Result.ok(socialService.updateProfile(uid, req));
    }
}
