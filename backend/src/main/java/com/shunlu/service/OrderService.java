package com.shunlu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.shunlu.common.BizException;
import com.shunlu.dto.PageResp;
import com.shunlu.dto.PostOrderReq;
import com.shunlu.entity.Order;
import com.shunlu.entity.Stall;
import com.shunlu.entity.User;
import com.shunlu.mapper.OrderMapper;
import com.shunlu.mapper.StallMapper;
import com.shunlu.mapper.UserMapper;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class OrderService {

    /** 无人接单自动下架的时限（分钟），与产品方案一致 */
    private static final long EXPIRE_MINUTES = 60;

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final StallMapper stallMapper;
    private final SafetyService safetyService;
    private final PushService pushService;

    public OrderService(OrderMapper orderMapper, UserMapper userMapper,
                        StallMapper stallMapper, SafetyService safetyService,
                        PushService pushService) {
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.stallMapper = stallMapper;
        this.safetyService = safetyService;
        this.pushService = pushService;
    }

    /** 发单 */
    @Transactional
    public Order create(Long uid, PostOrderReq req) {
        User user = userMapper.selectById(uid);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        if (req.getStallId() == null) {
            throw new BizException(400, "请选择档口");
        }
        Stall stall = stallMapper.selectById(req.getStallId());
        if (stall == null) {
            throw new BizException(400, "档口不存在");
        }
        if (req.getItems() == null || req.getItems().trim().isEmpty()) {
            throw new BizException(400, "请填写菜品");
        }
        if (req.getItems().trim().length() > 255) {
            throw new BizException(400, "菜品最多 255 个字");
        }
        if (req.getEstPrice() == null) {
            throw new BizException(400, "请填写预估饭钱");
        }
        if (req.getEstPrice().signum() < 0) {
            throw new BizException(400, "预估饭钱不能为负数");
        }
        BigDecimal tip = req.getTip() == null ? BigDecimal.ZERO : req.getTip();
        if (tip.signum() < 0) {
            throw new BizException(400, "小费不能为负数");
        }
        String room = req.getRoom() == null || req.getRoom().trim().isEmpty()
                ? user.getRoom() : req.getRoom().trim();
        if (room == null || !room.matches("\\d{3,5}")) {
            throw new BizException(400, "宿舍号格式不正确，如 512");
        }
        if (req.getRemark() != null && req.getRemark().length() > 255) {
            throw new BizException(400, "备注最多 255 个字");
        }
        safetyService.requireNotRestricted(uid);

        Order o = new Order();
        o.setBuyerId(uid);
        o.setGender(user.getGender());
        o.setBuilding(user.getBuilding());
        o.setRoom(room);
        o.setStallId(req.getStallId());
        o.setItems(req.getItems().trim());
        o.setEstPrice(req.getEstPrice());
        o.setTip(tip);
        o.setExpectTime(req.getExpectTime());
        o.setRemark(req.getRemark());
        o.setShowTagsAfter(req.getShowTagsAfter() == null ? Boolean.TRUE : req.getShowTagsAfter());
        o.setStatus("待接单");
        o.setCreatedAt(LocalDateTime.now());
        orderMapper.insert(o);
        fill(o);
        pushService.newOrder(o);
        return o;
    }

    /**
     * 公告板：同栋（可扩相邻楼栋）、同性、未过期的待接单，排除自己的单与拉黑关系。
     * 楼栋与相邻楼栋均由服务端按当前用户推导，不信任客户端传值。
     */
    public PageResp<Order> nearby(Long uid, boolean expand, int page, int size) {
        User me = userMapper.selectById(uid);
        if (me == null) {
            throw new BizException(401, "用户不存在");
        }
        int p = Math.max(1, page);
        int s = Math.max(1, Math.min(50, size));
        LambdaQueryWrapper<Order> qw = new LambdaQueryWrapper<>();
        qw.eq(Order::getStatus, "待接单")
                .eq(Order::getGender, me.getGender())
                .ne(Order::getBuyerId, uid)
                .ge(Order::getCreatedAt, LocalDateTime.now().minusMinutes(EXPIRE_MINUTES));

        if (expand) {
            String adjacent = adjacentOf(me.getBuilding());
            if (adjacent != null) {
                qw.and(w -> w.eq(Order::getBuilding, me.getBuilding())
                        .or().eq(Order::getBuilding, adjacent));
            } else {
                qw.eq(Order::getBuilding, me.getBuilding());
            }
        } else {
            qw.eq(Order::getBuilding, me.getBuilding());
        }

        Set<Long> blocked = safetyService.blockedEitherWay(uid);
        if (!blocked.isEmpty()) {
            qw.notIn(Order::getBuyerId, blocked);
        }
        long total = orderMapper.selectCount(qw);
        qw.orderByAsc(Order::getCreatedAt).orderByAsc(Order::getId);
        qw.last("LIMIT " + s + " OFFSET " + ((long) (p - 1) * s));
        List<Order> rows = orderMapper.selectList(qw);
        return PageResp.of(fillAll(rows), total, p, s);
    }

    /** 我的：我发布的 + 我接的单（分页） */
    public PageResp<Order> mine(Long uid, int page, int size) {
        return mine(uid, page, size, false);
    }

    public PageResp<Order> mine(Long uid, int page, int size, boolean activeBuyerOnly) {
        int p = Math.max(1, page);
        int s = Math.max(1, Math.min(50, size));
        LambdaQueryWrapper<Order> qw = new LambdaQueryWrapper<>();
        if (activeBuyerOnly) {
            qw.eq(Order::getBuyerId, uid).in(Order::getStatus, "待接单", "已接单", "已送达");
        } else {
            qw.and(w -> w.eq(Order::getBuyerId, uid).or().eq(Order::getRunnerId, uid));
        }
        long total = orderMapper.selectCount(qw);
        qw.orderByDesc(Order::getCreatedAt).orderByDesc(Order::getId);
        qw.last("LIMIT " + s + " OFFSET " + ((long) (p - 1) * s));
        List<Order> rows = orderMapper.selectList(qw);
        return PageResp.of(fillAll(rows), total, p, s);
    }

    public Order detail(Long uid, Long id) {
        Order o = requireOrder(id);
        boolean participant = uid.equals(o.getBuyerId()) || uid.equals(o.getRunnerId());
        if (!participant) {
            User me = userMapper.selectById(uid);
            if (me == null || !o.getGender().equals(me.getGender())) {
                throw new BizException(403, "只能查看同性别楼栋的带饭信息");
            }
            if (safetyService.isBlocked(uid, o.getBuyerId())) {
                throw new BizException(403, "该用户的订单对你不可见");
            }
        }
        fill(o);
        if (!participant) {
            // 接单前（以及非参与者）只露楼层，宿舍号仅订单双方可见
            o.setRoom(floorOf(o.getRoom()));
        }
        return o;
    }

    /** 抢单：先到先得，只有一个人能成功 */
    @Transactional
    public Order accept(Long uid, Long id) {
        Order o = requireOrder(id);
        User me = userMapper.selectById(uid);
        if (me == null) {
            throw new BizException(401, "用户不存在");
        }
        if (uid.equals(o.getBuyerId())) {
            throw new BizException(400, "不能接自己发布的单");
        }
        if (!o.getGender().equals(me.getGender())) {
            throw new BizException(403, "只能接同性别的单");
        }
        if (safetyService.isBlocked(uid, o.getBuyerId())) {
            throw new BizException(403, "你们之间已拉黑，无法接单");
        }
        if (isExpired(o)) {
            throw new BizException(409, "这单已超时下架");
        }
        safetyService.requireNotRestricted(uid);

        LambdaUpdateWrapper<Order> uw = new LambdaUpdateWrapper<>();
        uw.eq(Order::getId, id)
                .isNull(Order::getRunnerId)
                .eq(Order::getStatus, "待接单")
                .set(Order::getRunnerId, uid)
                .set(Order::getStatus, "已接单")
                .set(Order::getAcceptedAt, LocalDateTime.now());
        int rows = orderMapper.update(null, uw);
        if (rows != 1) {
            throw new BizException(409, "手慢了，这单已经被别人接下了");
        }
        Order accepted = fill(orderMapper.selectById(id));
        pushService.orderStatus(accepted.getBuyerId(), "order.accepted", accepted);
        return accepted;
    }

    @Transactional
    public Order deliver(Long uid, Long id) {
        Order o = orderMapper.selectById(id);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        if (!uid.equals(o.getRunnerId())) {
            throw new BizException(403, "只有接单方才能标记送达");
        }
        if (!"已接单".equals(o.getStatus())) {
            throw new BizException(400, "当前状态不能标记送达");
        }
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, id)
                .eq(Order::getRunnerId, uid)
                .eq(Order::getStatus, "已接单")
                .set(Order::getStatus, "已送达")
                .set(Order::getDeliveredAt, LocalDateTime.now()));
        if (rows != 1) {
            throw new BizException(409, "订单状态已变化，请刷新后重试");
        }
        Order updated = fill(orderMapper.selectById(id));
        pushService.orderStatus(updated.getBuyerId(), "order.delivered", updated);
        return updated;
    }

    @Transactional
    public Order confirm(Long uid, Long id, BigDecimal actualPrice) {
        Order o = orderMapper.selectById(id);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        if (!uid.equals(o.getBuyerId())) {
            throw new BizException(403, "只有下单方才能确认收货");
        }
        if (!"已送达".equals(o.getStatus())) {
            throw new BizException(400, "当前状态不能确认收货");
        }
        if (actualPrice != null && actualPrice.signum() < 0) {
            throw new BizException(400, "实付饭钱不能为负数");
        }
        BigDecimal price = actualPrice == null ? o.getEstPrice() : actualPrice;
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, id)
                .eq(Order::getBuyerId, uid)
                .eq(Order::getStatus, "已送达")
                .set(Order::getActualPrice, price)
                .set(Order::getStatus, "已完成")
                .set(Order::getFinishedAt, LocalDateTime.now()));
        if (rows != 1) {
            throw new BizException(409, "订单状态已变化，请刷新后重试");
        }
        Order updated = fill(orderMapper.selectById(id));
        pushService.orderStatus(updated.getRunnerId(), "order.confirmed", updated);
        return updated;
    }

    /** 取消：下单方取消 / 接单方取消接单（退回待接单）；接单后取消记爽约 */
    @Transactional
    public Order cancel(Long uid, Long id, String reason) {
        Order o = requireOrder(id);
        String r = reason == null || reason.trim().isEmpty() ? "未说明" : reason.trim();
        if (r.length() > 100) {
            throw new BizException(400, "取消原因最多 100 个字");
        }
        Long notifyUid = null;
        String by;
        if (uid.equals(o.getBuyerId())) {
            if (!"待接单".equals(o.getStatus()) && !"已接单".equals(o.getStatus())) {
                throw new BizException(400, "当前状态不能取消");
            }
            String oldStatus = o.getStatus();
            int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, id)
                    .eq(Order::getBuyerId, uid)
                    .eq(Order::getStatus, oldStatus)
                    .set(Order::getStatus, "已取消")
                    .set(Order::getCancelReason, r));
            if (rows != 1) {
                throw new BizException(409, "订单状态已变化，请刷新后重试");
            }
            if ("已接单".equals(oldStatus)) {
                safetyService.recordNoShow(uid, id, "buyer", r);
                notifyUid = o.getRunnerId();
            }
            by = "buyer";
        } else if (uid.equals(o.getRunnerId())) {
            if (!"已接单".equals(o.getStatus())) {
                throw new BizException(400, "当前状态不能取消接单");
            }
            int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, id)
                    .eq(Order::getRunnerId, uid)
                    .eq(Order::getStatus, "已接单")
                    .set(Order::getStatus, "待接单")
                    .set(Order::getRunnerId, null)
                    .set(Order::getAcceptedAt, null));
            if (rows != 1) {
                throw new BizException(409, "订单状态已变化，请刷新后重试");
            }
            safetyService.recordNoShow(uid, id, "runner", r);
            notifyUid = o.getBuyerId();
            by = "runner";
        } else {
            throw new BizException(403, "无权操作该订单");
        }
        Order updated = fill(orderMapper.selectById(id));
        if (notifyUid != null) {
            pushService.orderStatus(notifyUid, "order.canceled", updated, Map.of("by", by));
        }
        return updated;
    }

    /** 每分钟把超过 60 分钟无人接的单标记为已下架（大厅同时按时间即时过滤） */
    @Transactional
    @Scheduled(fixedDelay = 60_000)
    @SchedulerLock(name = "expireStaleOrders", lockAtMostFor = "PT55S")
    public void expireStale() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(EXPIRE_MINUTES);
        List<Order> stale = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, "待接单")
                .lt(Order::getCreatedAt, deadline));
        for (Order o : stale) {
            int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, o.getId())
                    .eq(Order::getStatus, "待接单")
                    .lt(Order::getCreatedAt, deadline)
                    .set(Order::getStatus, "已下架"));
            if (rows != 1) {
                continue;
            }
            o.setStatus("已下架");
            fill(o);
            pushService.orderStatus(o.getBuyerId(), "order.expired", o);
        }
    }

    // ---------- 内部工具 ----------

    private Order requireOrder(Long id) {
        Order o = orderMapper.selectById(id);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        return o;
    }

    private boolean isExpired(Order o) {
        return "待接单".equals(o.getStatus())
                && o.getCreatedAt() != null
                && o.getCreatedAt().plusMinutes(EXPIRE_MINUTES).isBefore(LocalDateTime.now());
    }

    /** 「512」→「5楼」：非参与者只露楼层 */
    private String floorOf(String room) {
        if (room == null || room.trim().isEmpty()) {
            return "";
        }
        return room.trim().substring(0, 1) + "楼";
    }

    /** 相邻楼栋：男 3栋↔4栋，女 7栋↔8栋 */
    private String adjacentOf(String building) {
        if ("3栋".equals(building)) {
            return "4栋";
        }
        if ("4栋".equals(building)) {
            return "3栋";
        }
        if ("7栋".equals(building)) {
            return "8栋";
        }
        if ("8栋".equals(building)) {
            return "7栋";
        }
        return null;
    }

    private List<Order> fillAll(List<Order> list) {
        if (list == null || list.isEmpty()) {
            return list == null ? new ArrayList<>() : list;
        }
        Set<Long> userIds = new java.util.HashSet<>();
        Set<Long> stallIds = new java.util.HashSet<>();
        for (Order o : list) {
            if (o.getBuyerId() != null) {
                userIds.add(o.getBuyerId());
            }
            if (o.getRunnerId() != null) {
                userIds.add(o.getRunnerId());
            }
            if (o.getStallId() != null) {
                stallIds.add(o.getStallId());
            }
        }
        Map<Long, User> users = new java.util.HashMap<>();
        if (!userIds.isEmpty()) {
            for (User u : userMapper.selectBatchIds(userIds)) {
                users.put(u.getId(), u);
            }
        }
        Map<Long, Stall> stalls = new java.util.HashMap<>();
        if (!stallIds.isEmpty()) {
            for (Stall st : stallMapper.selectBatchIds(stallIds)) {
                stalls.put(st.getId(), st);
            }
        }
        for (Order o : list) {
            User buyer = users.get(o.getBuyerId());
            if (buyer != null) {
                o.setBuyerName(buyer.getNickname());
            }
            User runner = o.getRunnerId() == null ? null : users.get(o.getRunnerId());
            if (runner != null) {
                o.setRunnerName(runner.getNickname());
            }
            Stall stall = o.getStallId() == null ? null : stalls.get(o.getStallId());
            if (stall != null) {
                o.setStallName(stall.getName());
                o.setCanteen(stall.getCanteen());
            }
        }
        return list;
    }

    private Order fill(Order o) {
        if (o.getBuyerId() != null) {
            User b = userMapper.selectById(o.getBuyerId());
            if (b != null) {
                o.setBuyerName(b.getNickname());
            }
        }
        if (o.getRunnerId() != null) {
            User r = userMapper.selectById(o.getRunnerId());
            if (r != null) {
                o.setRunnerName(r.getNickname());
            }
        }
        if (o.getStallId() != null) {
            Stall s = stallMapper.selectById(o.getStallId());
            if (s != null) {
                o.setStallName(s.getName());
                o.setCanteen(s.getCanteen());
            }
        }
        return o;
    }
}
