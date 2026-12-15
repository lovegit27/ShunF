-- ============================================================
-- 顺路带个饭 · 数据库初始化脚本（MySQL 8）
-- 用法：mysql -uroot -p < schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS shunlu DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE shunlu;

-- ---------- 用户 ----------
CREATE TABLE IF NOT EXISTS users (
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    nickname       VARCHAR(50)  NOT NULL,
    password       VARCHAR(100) NOT NULL,
    gender         VARCHAR(4)   NOT NULL COMMENT '男/女',
    building       VARCHAR(20)  NOT NULL COMMENT '楼栋，如 3栋',
    room           VARCHAR(10)  NOT NULL COMMENT '宿舍号，如 512',
    bio            VARCHAR(200) DEFAULT NULL,
    tags           VARCHAR(500) DEFAULT '[]' COMMENT '兴趣标签 JSON 数组',
    tag_visibility VARCHAR(10)  DEFAULT 'after' COMMENT 'always/after/never',
    created_at     DATETIME     DEFAULT CURRENT_TIMESTAMP,
    KEY idx_building (building)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户';

-- ---------- 档口 ----------
CREATE TABLE IF NOT EXISTS stalls (
    id        BIGINT PRIMARY KEY AUTO_INCREMENT,
    canteen   VARCHAR(20) NOT NULL,
    name      VARCHAR(50) NOT NULL,
    category  VARCHAR(20) DEFAULT NULL,
    avg_price DECIMAL(10,2) DEFAULT 0,
    UNIQUE KEY uk_canteen_name (canteen, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='食堂档口';

-- ---------- 订单 ----------
CREATE TABLE IF NOT EXISTS orders (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    buyer_id        BIGINT NOT NULL COMMENT '下单方',
    gender          VARCHAR(4) NOT NULL COMMENT '下单方性别，用于仅同性可见',
    runner_id       BIGINT DEFAULT NULL COMMENT '接单方，空=待接单',
    building        VARCHAR(20) NOT NULL,
    room            VARCHAR(10) NOT NULL,
    stall_id        BIGINT NOT NULL,
    items           VARCHAR(255) NOT NULL,
    est_price       DECIMAL(10,2) NOT NULL,
    actual_price    DECIMAL(10,2) DEFAULT NULL,
    tip             DECIMAL(10,2) DEFAULT 0,
    expect_time     VARCHAR(10) DEFAULT NULL COMMENT '如 12:00',
    status          VARCHAR(10) NOT NULL DEFAULT '待接单'
                    COMMENT '待接单/已接单/已送达/已完成/已取消/已下架',
    remark          VARCHAR(255) DEFAULT NULL,
    cancel_reason   VARCHAR(100) DEFAULT NULL COMMENT '取消原因，仅内部记录不对外展示',
    show_tags_after TINYINT(1) DEFAULT 1,
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    accepted_at     DATETIME DEFAULT NULL,
    delivered_at    DATETIME DEFAULT NULL,
    finished_at     DATETIME DEFAULT NULL,
    KEY idx_status (status),
    KEY idx_building (building),
    KEY idx_buyer (buyer_id),
    KEY idx_runner (runner_id),
    KEY idx_gender_status (gender, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='带饭订单';

-- ---------- 感谢（替代评分） ----------
CREATE TABLE IF NOT EXISTS thanks (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id   BIGINT NOT NULL,
    from_id    BIGINT NOT NULL,
    to_id      BIGINT NOT NULL,
    type       VARCHAR(20) NOT NULL COMMENT '感谢/点赞/请喝奶茶',
    message    VARCHAR(200) DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_order_from (order_id, from_id),
    KEY idx_to (to_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='感谢/点赞';

-- ---------- 邀约 ----------
CREATE TABLE IF NOT EXISTS invites (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    from_id    BIGINT NOT NULL,
    to_id      BIGINT NOT NULL,
    order_id   BIGINT DEFAULT NULL,
    type       VARCHAR(20) NOT NULL COMMENT '开黑/健身/约饭/自习/其他',
    message    VARCHAR(200) DEFAULT NULL,
    status     VARCHAR(10) NOT NULL DEFAULT '待回应' COMMENT '待回应/已接受/已婉拒',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_to (to_id),
    KEY idx_pair (from_id, to_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='邀约';

-- ---------- 好友 ----------
CREATE TABLE IF NOT EXISTS friendships (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_a     BIGINT NOT NULL,
    user_b     BIGINT NOT NULL,
    order_id   BIGINT DEFAULT NULL,
    stall_name VARCHAR(100) DEFAULT NULL COMMENT '结缘来源',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_pair (user_a, user_b),
    KEY idx_b (user_b)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='好友关系';

-- ---------- 举报 ----------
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

-- ---------- 拉黑 ----------
CREATE TABLE IF NOT EXISTS blocks (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id    BIGINT NOT NULL COMMENT '发起拉黑的人',
    blocked_id BIGINT NOT NULL COMMENT '被拉黑的人',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_blocked (user_id, blocked_id),
    KEY idx_blocked (blocked_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拉黑名单';

-- ---------- 爽约记录 ----------
CREATE TABLE IF NOT EXISTS no_shows (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id    BIGINT NOT NULL COMMENT '爽约方',
    order_id   BIGINT NOT NULL,
    role       VARCHAR(10) NOT NULL COMMENT 'buyer/runner',
    reason     VARCHAR(100) DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='爽约记录';

-- ---------- 通知（推送历史 + 未读） ----------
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

-- ---------- 档口种子数据 ----------
INSERT IGNORE INTO stalls (canteen, name, category, avg_price) VALUES
('一食堂', '麻辣香锅', '川味', 18.00),
('一食堂', '黄焖鸡米饭', '快餐', 16.00),
('一食堂', '螺蛳粉', '粉面', 13.00),
('一食堂', '兰州拉面', '粉面', 12.00),
('一食堂', '自选快餐', '快餐', 15.00),
('二食堂', '汉堡炸鸡', '快餐', 20.00),
('二食堂', '麻辣烫', '川味', 16.00),
('二食堂', '盖浇饭', '快餐', 14.00);
