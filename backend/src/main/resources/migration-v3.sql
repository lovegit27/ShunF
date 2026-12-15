-- ============================================================
-- 顺路带个饭 · v3：推送历史持久化与未读
-- 用法：mysql -uroot -p shunlu < migration-v3.sql
-- ============================================================
USE shunlu;

CREATE TABLE IF NOT EXISTS notifications (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id    BIGINT NOT NULL COMMENT '接收人',
    type       VARCHAR(30) NOT NULL COMMENT 'order.new/order.accepted/.../invite.new/thanks.new/friend.new',
    payload    TEXT NOT NULL COMMENT '事件 data 的 JSON',
    read_at    DATETIME DEFAULT NULL COMMENT '为空表示未读',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user_created (user_id, created_at),
    KEY idx_user_read (user_id, read_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知历史';
