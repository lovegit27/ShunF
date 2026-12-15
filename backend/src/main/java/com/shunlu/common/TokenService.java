package com.shunlu.common;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * 标准 JWT（HS256）签发与校验。
 *
 * <p>两类 token：
 * <ul>
 *   <li>access token：REST 接口使用，含 role=purpose access 与用户 token_version；</li>
 *   <li>WS ticket：仅用于 WebSocket 握手，短有效期（默认 60 秒），不能访问 REST。</li>
 * </ul>
 * 密钥与有效期来自配置。
 */
@Component
public class TokenService {

    private static final String ISSUER = "shunlu";
    private static final String PURPOSE_ACCESS = "access";
    private static final String PURPOSE_WS = "ws";
    private static final String CLAIM_PURPOSE = "purpose";
    private static final String CLAIM_VERSION = "ver";

    private final SecretKey key;
    private final long expireMillis;
    private final long wsTicketMillis;

    public record TokenClaims(Long userId, int tokenVersion, String purpose) {
    }

    public TokenService(@Value("${shunlu.token-secret}") String secret,
                        @Value("${shunlu.token-expire-days:1}") long expireDays,
                        @Value("${shunlu.ws-ticket-seconds:60}") long wsTicketSeconds) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("shunlu.token-secret 至少需要 32 字节（HS256）");
        }
        if (expireDays <= 0) {
            throw new IllegalStateException("shunlu.token-expire-days 必须为正数");
        }
        if (wsTicketSeconds <= 0 || wsTicketSeconds > 300) {
            throw new IllegalStateException("shunlu.ws-ticket-seconds 必须在 1-300 秒之间");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expireMillis = expireDays * 24L * 3600L * 1000L;
        this.wsTicketMillis = wsTicketSeconds * 1000L;
    }

    public String create(Long userId, int tokenVersion) {
        return build(userId, tokenVersion, PURPOSE_ACCESS, expireMillis);
    }

    public String createWsTicket(Long userId, int tokenVersion) {
        return build(userId, tokenVersion, PURPOSE_WS, wsTicketMillis);
    }

    public long getWsTicketSeconds() {
        return wsTicketMillis / 1000L;
    }

    /** 校验 access token；无效、类型不符或版本声明缺失返回 null */
    public TokenClaims parseAccess(String token) {
        return parse(token, PURPOSE_ACCESS);
    }

    /** 校验 WebSocket ticket；access token 不能当 ticket 使用 */
    public TokenClaims parseWsTicket(String ticket) {
        return parse(ticket, PURPOSE_WS);
    }

    private String build(Long userId, int tokenVersion, String purpose, long ttlMillis) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(userId))
                .claim(CLAIM_PURPOSE, purpose)
                .claim(CLAIM_VERSION, tokenVersion)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(ttlMillis)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    private TokenClaims parse(String token, String expectedPurpose) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            io.jsonwebtoken.Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(ISSUER)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String purpose = claims.get(CLAIM_PURPOSE, String.class);
            if (!expectedPurpose.equals(purpose)) {
                return null;
            }
            Integer version = claims.get(CLAIM_VERSION, Integer.class);
            if (version == null) {
                return null;
            }
            Long uid = Long.valueOf(claims.getSubject());
            return new TokenClaims(uid, version, purpose);
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}
