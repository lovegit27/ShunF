package com.shunlu.config;

import com.shunlu.common.TokenService;
import com.shunlu.mapper.UserMapper;
import com.shunlu.service.PushWebSocketHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * 实时推送入口：wss://host/ws?ticket=&lt;短期 ticket&gt;（POST /api/auth/ws-ticket 获取）
 * 生产环境应通过 SHUNLU_WS_ORIGINS 配置前端域名白名单，并使用 wss。
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final PushWebSocketHandler handler;
    private final TokenService tokenService;
    private final UserMapper userMapper;
    private final String[] allowedOrigins;

    public WebSocketConfig(PushWebSocketHandler handler,
                           TokenService tokenService,
                           UserMapper userMapper,
                           @Value("${shunlu.ws-allowed-origins:*}") String allowedOrigins) {
        this.handler = handler;
        this.tokenService = tokenService;
        this.userMapper = userMapper;
        this.allowedOrigins = allowedOrigins.split("\\s*,\\s*");
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws")
                .addInterceptors(new WebSocketHandshakeInterceptor(tokenService, userMapper))
                .setAllowedOriginPatterns(allowedOrigins);
    }
}
