package com.shunlu.config;

import com.shunlu.common.TokenService;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * WebSocket 握手鉴权：浏览器无法在 WS 握手里带 Authorization 头，
 * 因此从查询参数取 JWT（wss://.../ws?token=...）。生产环境须使用 wss。
 */
public class WebSocketHandshakeInterceptor implements HandshakeInterceptor {

    private final TokenService tokenService;

    public WebSocketHandshakeInterceptor(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = UriComponentsBuilder.fromUri(request.getURI()).build()
                .getQueryParams().getFirst("token");
        Long uid = tokenService.parse(token);
        if (uid == null) {
            return false;
        }
        attributes.put("uid", uid);
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // no-op
    }
}
