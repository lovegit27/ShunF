-- ============================================================
-- 顺路带个饭 · Flyway V3：认证安全、限流与调度锁
-- ============================================================

-- 1) JWT 服务端失效：登出后 token_version + 1，旧 token 立即失效
ALTER TABLE users
    ADD COLUMN token_version INT NOT NULL DEFAULT 0 COMMENT 'JWT 版本号，登出/失效时递增';

-- 2) 登录失败限流（按昵称归一化后计数，15 分钟窗口，5 次失败锁定 15 分钟）
CREATE TABLE login_attempts (
    attempt_key     VARCHAR(190) PRIMARY KEY,
    fail_count      INT NOT NULL DEFAULT 0,
    first_failed_at DATETIME NOT NULL,
    locked_until    DATETIME DEFAULT NULL,
    updated_at      DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录失败限流';

-- 3) ShedLock 分布式调度锁
CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL,
    lock_until TIMESTAMP(3) NOT NULL,
    locked_at  TIMESTAMP(3) NOT NULL,
    locked_by  VARCHAR(255) NOT NULL,
    PRIMARY KEY (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='调度任务分布式锁';
