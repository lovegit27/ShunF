package com.shunlu.config;

import com.shunlu.common.TokenService;
import com.shunlu.service.PushWebSocketHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * 实时推送入口：ws://host/ws?token=&lt;JWT&gt;
 * 生产环境应通过 SHUNLU_WS_ORIGINS 配置前端域名白名单，并使用 wss。
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final PushWebSocketHandler handler;
    private final TokenService tokenService;
    private final String[] allowedOrigins;

    public WebSocketConfig(PushWebSocketHandler handler,
                           TokenService tokenService,
                           @Value("${shunlu.ws-allowed-origins:*}") String allowedOrigins) {
        this.handler = handler;
        this.tokenService = tokenService;
        this.allowedOrigins = allowedOrigins.split("\\s*,\\s*");
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws")
                .addInterceptors(new WebSocketHandshakeInterceptor(tokenService))
                .setAllowedOriginPatterns(allowedOrigins);
    }
}
