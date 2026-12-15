package com.shunlu.config;

import com.shunlu.common.TokenService;
import com.shunlu.entity.User;
import com.shunlu.mapper.UserMapper;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * WebSocket 握手鉴权：浏览器无法在 WS 握手里带 Authorization 头，
 * 因此从查询参数取短期 ticket（POST /api/auth/ws-ticket 获取，默认 60 秒有效）。
 * 普通 access token 不能直接作为 ticket 使用。
 */
public class WebSocketHandshakeInterceptor implements HandshakeInterceptor {

    private final TokenService tokenService;
    private final UserMapper userMapper;

    public WebSocketHandshakeInterceptor(TokenService tokenService, UserMapper userMapper) {
        this.tokenService = tokenService;
        this.userMapper = userMapper;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String ticket = UriComponentsBuilder.fromUri(request.getURI()).build()
                .getQueryParams().getFirst("ticket");
        TokenService.TokenClaims claims = tokenService.parseWsTicket(ticket);
        if (claims == null) {
            return false;
        }
        User user = userMapper.selectById(claims.userId());
        int currentVersion = user == null || user.getTokenVersion() == null ? 0 : user.getTokenVersion();
        if (user == null || claims.tokenVersion() != currentVersion) {
            return false;
        }
        attributes.put("uid", claims.userId());
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // no-op
    }
}
