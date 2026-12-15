-- ============================================================
-- 顺路带个饭 · v2 升级脚本（已有库执行一次）
-- 用法：mysql -uroot -p shunlu < migration-v2.sql
-- 新库直接执行 schema.sql 即可，无需本文件。
-- ============================================================
USE shunlu;

-- 订单：仅同性可见 + 取消原因
ALTER TABLE orders
    ADD COLUMN gender VARCHAR(4) NULL COMMENT '下单方性别，用于仅同性可见' AFTER buyer_id,
    ADD COLUMN cancel_reason VARCHAR(100) NULL COMMENT '取消原因，仅内部记录不对外展示' AFTER remark;

UPDATE orders o JOIN users u ON o.buyer_id = u.id
SET o.gender = u.gender
WHERE o.gender IS NULL OR o.gender = '';

ALTER TABLE orders MODIFY gender VARCHAR(4) NOT NULL COMMENT '下单方性别，用于仅同性可见';

CREATE INDEX idx_gender_status ON orders (gender, status);

-- 感谢：一人一单只能表达一次
ALTER TABLE thanks ADD UNIQUE KEY uk_order_from (order_id, from_id);
ALTER TABLE thanks ADD KEY idx_to (to_id);

-- 邀约 / 好友索引
ALTER TABLE invites ADD KEY idx_pair (from_id, to_id, status);
ALTER TABLE friendships ADD UNIQUE KEY uk_pair (user_a, user_b);

-- 举报
CREATE TABLE IF NOT EXISTS reports (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id   BIGINT NOT NULL,
    from_id    BIGINT NOT NULL,
    to_id      BIGINT NOT NULL,
    reason     VARCHAR(20) NOT NULL COMMENT '爽约/骚扰/虚假信息/其他',
    detail     VARCHAR(200) DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_order_from (order_id, from_id),
    KEY idx_to (to_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='举报记录';

-- 拉黑
CREATE TABLE IF NOT EXISTS blocks (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id    BIGINT NOT NULL COMMENT '发起拉黑的人',
    blocked_id BIGINT NOT NULL COMMENT '被拉黑的人',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_blocked (user_id, blocked_id),
    KEY idx_blocked (blocked_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拉黑名单';

-- 爽约记录
CREATE TABLE IF NOT EXISTS no_shows (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id    BIGINT NOT NULL COMMENT '爽约方',
    order_id   BIGINT NOT NULL,
    role       VARCHAR(10) NOT NULL COMMENT 'buyer/runner',
    reason     VARCHAR(100) DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='爽约记录';
