-- ============================================================
-- 顺路带个饭 · Flyway V2：唯一约束、索引、外键
-- 兼容已有数据库（baseline 版本 1 时只执行本文件）。
-- ============================================================

-- 1) 昵称唯一（登录标识）
ALTER TABLE users
    ADD UNIQUE KEY uk_users_nickname (nickname);

-- 2) 同一对用户最多一条待回应邀约（双向），已接受/已婉拒/已过期不参与唯一约束
ALTER TABLE invites
    ADD COLUMN pending_pair VARCHAR(64)
        GENERATED ALWAYS AS (
            CASE WHEN status = '待回应'
                 THEN CONCAT(LEAST(from_id, to_id), ':', GREATEST(from_id, to_id))
                 ELSE NULL END
        ) STORED,
    ADD UNIQUE KEY uk_invites_pending_pair (pending_pair);

-- 3) 查询索引
ALTER TABLE orders
    ADD KEY idx_status_created (status, created_at),
    ADD KEY idx_gender_building_status (gender, building, status, created_at);
ALTER TABLE invites
    ADD KEY idx_from_created (from_id, created_at);
ALTER TABLE no_shows
    ADD KEY idx_user_created (user_id, created_at);
ALTER TABLE notifications
    ADD KEY idx_created (created_at);

-- 4) 外键（数据完整性；测试/清理按子表到父表顺序删除）
ALTER TABLE orders
    ADD CONSTRAINT fk_orders_buyer FOREIGN KEY (buyer_id) REFERENCES users (id),
    ADD CONSTRAINT fk_orders_runner FOREIGN KEY (runner_id) REFERENCES users (id),
    ADD CONSTRAINT fk_orders_stall FOREIGN KEY (stall_id) REFERENCES stalls (id);

ALTER TABLE thanks
    ADD CONSTRAINT fk_thanks_order FOREIGN KEY (order_id) REFERENCES orders (id),
    ADD CONSTRAINT fk_thanks_from FOREIGN KEY (from_id) REFERENCES users (id),
    ADD CONSTRAINT fk_thanks_to FOREIGN KEY (to_id) REFERENCES users (id);

ALTER TABLE invites
    ADD CONSTRAINT fk_invites_from FOREIGN KEY (from_id) REFERENCES users (id),
    ADD CONSTRAINT fk_invites_to FOREIGN KEY (to_id) REFERENCES users (id),
    ADD CONSTRAINT fk_invites_order FOREIGN KEY (order_id) REFERENCES orders (id);

ALTER TABLE friendships
    ADD CONSTRAINT fk_friendships_user_a FOREIGN KEY (user_a) REFERENCES users (id),
    ADD CONSTRAINT fk_friendships_user_b FOREIGN KEY (user_b) REFERENCES users (id),
    ADD CONSTRAINT fk_friendships_order FOREIGN KEY (order_id) REFERENCES orders (id);

ALTER TABLE reports
    ADD CONSTRAINT fk_reports_order FOREIGN KEY (order_id) REFERENCES orders (id),
    ADD CONSTRAINT fk_reports_from FOREIGN KEY (from_id) REFERENCES users (id),
    ADD CONSTRAINT fk_reports_to FOREIGN KEY (to_id) REFERENCES users (id);

ALTER TABLE blocks
    ADD CONSTRAINT fk_blocks_user FOREIGN KEY (user_id) REFERENCES users (id),
    ADD CONSTRAINT fk_blocks_blocked FOREIGN KEY (blocked_id) REFERENCES users (id);

ALTER TABLE no_shows
    ADD CONSTRAINT fk_no_shows_user FOREIGN KEY (user_id) REFERENCES users (id),
    ADD CONSTRAINT fk_no_shows_order FOREIGN KEY (order_id) REFERENCES orders (id);

ALTER TABLE notifications
    ADD CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id);
