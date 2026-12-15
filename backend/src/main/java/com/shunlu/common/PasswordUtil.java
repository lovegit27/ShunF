package com.shunlu.common;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 密码哈希：BCrypt（随机盐、自适应成本）。
 *
 * <p>兼容历史数据：早期版本使用 SHA-256(固定盐) 存储。登录校验通过后，
 * 调用方可用 {@link #isLegacy(String)} 判断并立即用 BCrypt 重写，
 * 用户无感完成升级。
 */
public final class PasswordUtil {

    /** BCrypt 成本因子；12 约 200–300ms，兼顾安全与登录体验 */
    private static final int BCRYPT_STRENGTH = 12;

    /** 仅用于校验历史 SHA-256 哈希，不再用于新密码 */
    private static final String LEGACY_SALT = "shunlu::";

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(BCRYPT_STRENGTH);

    private PasswordUtil() {
    }

    public static String encode(String raw) {
        return ENCODER.encode(raw);
    }

    public static boolean matches(String raw, String hash) {
        if (raw == null || hash == null) {
            return false;
        }
        if (isBcrypt(hash)) {
            return ENCODER.matches(raw, hash);
        }
        return hash.equals(legacySha256(raw));
    }

    /** 是否为可升级的历史哈希（64 位十六进制 SHA-256） */
    public static boolean isLegacy(String hash) {
        return hash != null && hash.matches("[0-9a-fA-F]{64}");
    }

    private static boolean isBcrypt(String hash) {
        return hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$");
    }

    private static String legacySha256(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((LEGACY_SALT + raw).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("密码哈希失败", e);
        }
    }
}
