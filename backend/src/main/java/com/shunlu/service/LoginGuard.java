package com.shunlu.service;

import com.shunlu.common.BizException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * 登录失败限流：按昵称计数，15 分钟内连续失败 5 次锁定 15 分钟。
 * 状态落库（login_attempts），多实例共享；失败记录单独提交，不随登录 401 回滚。
 */
@Service
public class LoginGuard {

    static final int MAX_FAILURES = 5;
    static final int WINDOW_MINUTES = 15;
    static final int LOCK_MINUTES = 15;

    private final JdbcTemplate jdbc;

    public LoginGuard(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void checkAllowed(String rawNickname) {
        Attempt a = find(key(rawNickname), false);
        if (a != null && a.lockedUntil != null && a.lockedUntil.isAfter(LocalDateTime.now())) {
            throw new BizException(429, "登录失败次数过多，请 15 分钟后再试");
        }
    }

    @Transactional
    public void recordFailure(String rawNickname) {
        String key = key(rawNickname);
        LocalDateTime now = LocalDateTime.now();
        Attempt a = find(key, true);
        if (a == null) {
            jdbc.update("INSERT INTO login_attempts "
                            + "(attempt_key, fail_count, first_failed_at, locked_until, updated_at) "
                            + "VALUES (?, 1, ?, NULL, ?)",
                    key, Timestamp.valueOf(now), Timestamp.valueOf(now));
            return;
        }
        if (a.lockedUntil != null && a.lockedUntil.isAfter(now)) {
            return;
        }
        int count;
        LocalDateTime first;
        if (a.firstFailedAt == null || a.firstFailedAt.plusMinutes(WINDOW_MINUTES).isBefore(now)) {
            count = 1;
            first = now;
        } else {
            count = a.failCount + 1;
            first = a.firstFailedAt;
        }
        LocalDateTime lockedUntil = count >= MAX_FAILURES ? now.plusMinutes(LOCK_MINUTES) : null;
        jdbc.update("UPDATE login_attempts SET fail_count = ?, first_failed_at = ?, "
                        + "locked_until = ?, updated_at = ? WHERE attempt_key = ?",
                count, Timestamp.valueOf(first),
                lockedUntil == null ? null : Timestamp.valueOf(lockedUntil),
                Timestamp.valueOf(now), key);
    }

    @Transactional
    public void clear(String rawNickname) {
        jdbc.update("DELETE FROM login_attempts WHERE attempt_key = ?", key(rawNickname));
    }

    private Attempt find(String key, boolean forUpdate) {
        String sql = "SELECT fail_count, first_failed_at, locked_until FROM login_attempts "
                + "WHERE attempt_key = ?" + (forUpdate ? " FOR UPDATE" : "");
        return jdbc.query(sql, rs -> {
            if (!rs.next()) {
                return null;
            }
            Attempt a = new Attempt();
            a.failCount = rs.getInt(1);
            Timestamp first = rs.getTimestamp(2);
            a.firstFailedAt = first == null ? null : first.toLocalDateTime();
            Timestamp locked = rs.getTimestamp(3);
            a.lockedUntil = locked == null ? null : locked.toLocalDateTime();
            return a;
        }, key);
    }

    private String key(String rawNickname) {
        String normalized = rawNickname == null ? "" : rawNickname.trim().toLowerCase(Locale.ROOT);
        String key = "login:" + normalized;
        return key.length() > 190 ? key.substring(0, 190) : key;
    }

    private static final class Attempt {
        int failCount;
        LocalDateTime firstFailedAt;
        LocalDateTime lockedUntil;
    }
}
