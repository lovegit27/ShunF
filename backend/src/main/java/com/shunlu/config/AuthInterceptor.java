package com.shunlu.config;

import com.shunlu.common.TokenService;
import com.shunlu.entity.User;
import com.shunlu.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录拦截：校验 Authorization: Bearer &lt;JWT&gt; 的签名、类型与用户 token_version，
 * 通过后把 uid 放入 request attribute。
 */
public class AuthInterceptor implements HandlerInterceptor {

    private final TokenService tokenService;
    private final UserMapper userMapper;

    public AuthInterceptor(TokenService tokenService, UserMapper userMapper) {
        this.tokenService = tokenService;
        this.userMapper = userMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // 放行 CORS 预检
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String auth = request.getHeader("Authorization");
        String token = null;
        if (auth != null && auth.startsWith("Bearer ")) {
            token = auth.substring(7);
        }
        TokenService.TokenClaims claims = tokenService.parseAccess(token);
        if (claims == null) {
            return unauthorized(response);
        }
        User user = userMapper.selectById(claims.userId());
        int currentVersion = user == null || user.getTokenVersion() == null ? 0 : user.getTokenVersion();
        if (user == null || claims.tokenVersion() != currentVersion) {
            return unauthorized(response);
        }
        request.setAttribute("uid", claims.userId());
        return true;
    }

    private boolean unauthorized(HttpServletResponse response) throws Exception {
        response.setStatus(401);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"msg\":\"未登录或登录已过期\",\"data\":null}");
        return false;
    }
}
