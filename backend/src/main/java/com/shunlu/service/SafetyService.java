package com.shunlu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shunlu.common.BizException;
import com.shunlu.dto.ReportReq;
import com.shunlu.entity.Block;
import com.shunlu.entity.NoShow;
import com.shunlu.entity.Order;
import com.shunlu.entity.Report;
import com.shunlu.entity.User;
import com.shunlu.mapper.BlockMapper;
import com.shunlu.mapper.NoShowMapper;
import com.shunlu.mapper.OrderMapper;
import com.shunlu.mapper.ReportMapper;
import com.shunlu.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 隐私与安全域：举报 / 拉黑 / 爽约记录与资格限制。
 *
 * <p>规则来自产品方案第 9、11 节：
 * <ul>
 *   <li>接单后取消记爽约，近 30 天累计 3 次限制发单接单（不公开评分）；</li>
 *   <li>近 30 天被举报 3 次同样限制；</li>
 *   <li>拉黑双向生效：对方的单不再出现在我的公告板，也不能接我的单、向我发邀约。</li>
 * </ul>
 */
@Service
public class SafetyService {

    private static final int RESTRICT_THRESHOLD = 3;
    private static final int WINDOW_DAYS = 30;
    private static final List<String> REPORT_REASONS = List.of("爽约", "骚扰", "虚假信息", "其他");

    private final ReportMapper reportMapper;
    private final BlockMapper blockMapper;
    private final NoShowMapper noShowMapper;
    private final OrderMapper orderMapper;
    private final UserMapper userMapper;

    public SafetyService(ReportMapper reportMapper,
                         BlockMapper blockMapper,
                         NoShowMapper noShowMapper,
                         OrderMapper orderMapper,
                         UserMapper userMapper) {
        this.reportMapper = reportMapper;
        this.blockMapper = blockMapper;
        this.noShowMapper = noShowMapper;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
    }

    // ==================== 举报 ====================

    public Report report(Long uid, ReportReq req) {
        if (req == null || req.getOrderId() == null) {
            throw new BizException(400, "请选择要举报的订单");
        }
        String reason = req.getReason() == null ? "" : req.getReason().trim();
        if (!REPORT_REASONS.contains(reason)) {
            throw new BizException(400, "举报理由只能是：爽约 / 骚扰 / 虚假信息 / 其他");
        }
        Order o = orderMapper.selectById(req.getOrderId());
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        Long toId = partnerOf(uid, o);
        long dup = reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .eq(Report::getOrderId, o.getId())
                .eq(Report::getFromId, uid));
        if (dup > 0) {
            throw new BizException(409, "这一单你已经举报过了");
        }
        if (req.getDetail() != null && req.getDetail().length() > 200) {
            throw new BizException(400, "补充说明最多 200 个字");
        }
        Report r = new Report();
        r.setOrderId(o.getId());
        r.setFromId(uid);
        r.setToId(toId);
        r.setReason(reason);
        r.setDetail(req.getDetail());
        r.setCreatedAt(LocalDateTime.now());
        try {
            reportMapper.insert(r);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw new BizException(409, "这一单你已经举报过了");
        }
        return r;
    }

    // ==================== 拉黑 ====================

    /** 我发出的举报记录 */
    public List<Report> myReports(Long uid) {
        return reportMapper.selectList(new LambdaQueryWrapper<Report>()
                .eq(Report::getFromId, uid)
                .orderByDesc(Report::getCreatedAt));
    }

    /** 我的爽约记录（近 30 天用于限制判断） */
    public List<NoShow> myNoShows(Long uid) {
        return noShowMapper.selectList(new LambdaQueryWrapper<NoShow>()
                .eq(NoShow::getUserId, uid)
                .orderByDesc(NoShow::getCreatedAt));
    }

    public List<Block> blocks(Long uid) {
        List<Block> list = blockMapper.selectList(new LambdaQueryWrapper<Block>()
                .eq(Block::getUserId, uid)
                .orderByDesc(Block::getCreatedAt));
        List<Block> out = new ArrayList<>();
        for (Block b : list) {
            User u = userMapper.selectById(b.getBlockedId());
            if (u != null) {
                b.setBlockedName(u.getNickname());
                b.setBlockedBuilding(u.getBuilding());
            }
            out.add(b);
        }
        return out;
    }

    public Block block(Long uid, Long targetId) {
        if (targetId == null) {
            throw new BizException(400, "请选择要拉黑的人");
        }
        if (uid.equals(targetId)) {
            throw new BizException(400, "不能拉黑自己");
        }
        User target = userMapper.selectById(targetId);
        if (target == null) {
            throw new BizException(404, "用户不存在");
        }
        long dup = blockMapper.selectCount(new LambdaQueryWrapper<Block>()
                .eq(Block::getUserId, uid)
                .eq(Block::getBlockedId, targetId));
        if (dup == 0) {
            Block b = new Block();
            b.setUserId(uid);
            b.setBlockedId(targetId);
            b.setCreatedAt(LocalDateTime.now());
            try {
                blockMapper.insert(b);
            } catch (org.springframework.dao.DuplicateKeyException ignored) {
                // 并发重复拉黑：保持幂等
            }
        }
        Block saved = blockMapper.selectOne(new LambdaQueryWrapper<Block>()
                .eq(Block::getUserId, uid)
                .eq(Block::getBlockedId, targetId));
        saved.setBlockedName(target.getNickname());
        saved.setBlockedBuilding(target.getBuilding());
        return saved;
    }

    public void unblock(Long uid, Long targetId) {
        blockMapper.delete(new LambdaQueryWrapper<Block>()
                .eq(Block::getUserId, uid)
                .eq(Block::getBlockedId, targetId));
    }

    /** 双向拉黑集合：我拉黑的 + 拉黑我的 */
    public Set<Long> blockedEitherWay(Long uid) {
        Set<Long> ids = new LinkedHashSet<>();
        List<Block> mine = blockMapper.selectList(new LambdaQueryWrapper<Block>()
                .eq(Block::getUserId, uid));
        for (Block b : mine) {
            ids.add(b.getBlockedId());
        }
        List<Block> theirs = blockMapper.selectList(new LambdaQueryWrapper<Block>()
                .eq(Block::getBlockedId, uid));
        for (Block b : theirs) {
            ids.add(b.getUserId());
        }
        return ids;
    }

    public boolean isBlocked(Long a, Long b) {
        if (a == null || b == null || a.equals(b)) {
            return false;
        }
        long n = blockMapper.selectCount(new LambdaQueryWrapper<Block>()
                .and(w -> w.eq(Block::getUserId, a).eq(Block::getBlockedId, b))
                .or(w -> w.eq(Block::getUserId, b).eq(Block::getBlockedId, a)));
        return n > 0;
    }

    // ==================== 爽约 / 限制 ====================

    public void recordNoShow(Long uid, Long orderId, String role, String reason) {
        NoShow n = new NoShow();
        n.setUserId(uid);
        n.setOrderId(orderId);
        n.setRole(role);
        n.setReason(reason);
        n.setCreatedAt(LocalDateTime.now());
        noShowMapper.insert(n);
    }

    /** 发单 / 接单 / 邀约前检查：近期爽约或被举报过多则限制 */
    public void requireNotRestricted(Long uid) {
        LocalDateTime since = LocalDateTime.now().minusDays(WINDOW_DAYS);
        long noShows = noShowMapper.selectCount(new LambdaQueryWrapper<NoShow>()
                .eq(NoShow::getUserId, uid)
                .ge(NoShow::getCreatedAt, since));
        if (noShows >= RESTRICT_THRESHOLD) {
            throw new BizException(403, "近 " + WINDOW_DAYS + " 天爽约 " + noShows
                    + " 次，暂时限制发单 / 接单，请与对方友好协商");
        }
        long reports = reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .eq(Report::getToId, uid)
                .ge(Report::getCreatedAt, since));
        if (reports >= RESTRICT_THRESHOLD) {
            throw new BizException(403, "近 " + WINDOW_DAYS + " 天被举报 " + reports
                    + " 次，暂时限制发单 / 接单");
        }
    }

    // ==================== 内部工具 ====================

    /** 当前用户在这一单里的另一方 */
    private Long partnerOf(Long uid, Order o) {
        if (uid.equals(o.getBuyerId())) {
            if (o.getRunnerId() == null) {
                throw new BizException(400, "这一单还没有人接");
            }
            return o.getRunnerId();
        }
        if (uid.equals(o.getRunnerId())) {
            return o.getBuyerId();
        }
        throw new BizException(403, "只有订单双方才能举报");
    }
}
