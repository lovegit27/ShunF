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
 * <p>密钥与有效期来自配置：
 * <pre>
 * shunlu:
 *   token-secret: ${SHUNLU_TOKEN_SECRET:...}   # 至少 32 字节
 *   token-expire-days: 7
 * </pre>
 * 生产环境务必通过环境变量注入独立密钥，不要使用仓库里的开发默认值。
 */
@Component
public class TokenService {

    private static final String ISSUER = "shunlu";

    private final SecretKey key;
    private final long expireMillis;

    public TokenService(@Value("${shunlu.token-secret}") String secret,
                        @Value("${shunlu.token-expire-days:7}") long expireDays) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("shunlu.token-secret 至少需要 32 字节（HS256）");
        }
        if (expireDays <= 0) {
            throw new IllegalStateException("shunlu.token-expire-days 必须为正数");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expireMillis = expireDays * 24L * 3600L * 1000L;
    }

    public String create(Long userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(userId))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expireMillis)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** 校验签名、issuer 与过期时间；无效返回 null */
    public Long parse(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(ISSUER)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Long.valueOf(claims.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}
