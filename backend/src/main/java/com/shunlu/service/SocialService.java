package com.shunlu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shunlu.common.BizException;
import com.shunlu.dto.FriendsResp;
import com.shunlu.dto.InviteReq;
import com.shunlu.dto.MessagesResp;
import com.shunlu.dto.OrderSocialResp;
import com.shunlu.dto.PageResp;
import com.shunlu.dto.ThanksReq;
import com.shunlu.entity.Friendship;
import com.shunlu.entity.Invite;
import com.shunlu.entity.Order;
import com.shunlu.entity.Stall;
import com.shunlu.entity.Thanks;
import com.shunlu.entity.User;
import com.shunlu.mapper.FriendshipMapper;
import com.shunlu.mapper.InviteMapper;
import com.shunlu.mapper.OrderMapper;
import com.shunlu.mapper.StallMapper;
import com.shunlu.mapper.ThanksMapper;
import com.shunlu.mapper.UserMapper;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 破冰域：感谢 / 点赞 → 兴趣标签 → 邀约 → 好友与结缘。
 *
 * <p>规则来自产品方案：
 * <ul>
 *   <li>感谢只在订单完成后开放，替代评分，只做正面表达；</li>
 *   <li>标签按「全程 / 完成后 / 不展示」三档可见性对另一方披露；</li>
 *   <li>邀约只能从已完成的订单发起，婉拒不显示负面、不追问；</li>
 *   <li>好友由「邀约被接受」或「双方互点感谢」达成，统计私密、不做排行。</li>
 * </ul>
 */
@Service
public class SocialService {

    private static final List<String> THANK_TYPES = List.of("感谢", "点赞", "请喝奶茶");
    private static final List<String> INVITE_TYPES = List.of("开黑", "健身", "约饭", "自习", "其他");
    private static final List<String> VISIBILITIES = List.of("always", "after", "never");

    private static final String STATUS_PENDING = "待回应";
    private static final String STATUS_ACCEPTED = "已接受";
    private static final String STATUS_DECLINED = "已婉拒";
    private static final String STATUS_EXPIRED = "已过期";

    /** 邀约超过 7 天未回应自动过期，避免长期悬而未决 */
    private static final int INVITE_EXPIRE_DAYS = 7;

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final StallMapper stallMapper;
    private final ThanksMapper thanksMapper;
    private final InviteMapper inviteMapper;
    private final FriendshipMapper friendshipMapper;
    private final ObjectMapper objectMapper;
    private final SafetyService safetyService;
    private final PushService pushService;
    private final TransactionTemplate requiresNewTx;

    public SocialService(OrderMapper orderMapper,
                         UserMapper userMapper,
                         StallMapper stallMapper,
                         ThanksMapper thanksMapper,
                         InviteMapper inviteMapper,
                         FriendshipMapper friendshipMapper,
                         ObjectMapper objectMapper,
                         SafetyService safetyService,
                         PushService pushService,
                         PlatformTransactionManager txManager) {
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.stallMapper = stallMapper;
        this.thanksMapper = thanksMapper;
        this.inviteMapper = inviteMapper;
        this.friendshipMapper = friendshipMapper;
        this.objectMapper = objectMapper;
        this.safetyService = safetyService;
        this.pushService = pushService;
        this.requiresNewTx = new TransactionTemplate(txManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // ==================== 感谢 / 点赞 ====================

    @Transactional
    public Thanks sendThanks(Long uid, Long orderId, ThanksReq req) {
        Order o = requireOrder(orderId);
        if (!"已完成".equals(o.getStatus())) {
            throw new BizException(400, "带饭完成后才能表达感谢");
        }
        Long toId = partnerOf(uid, o);

        String type = req == null || isBlank(req.getType()) ? "感谢" : req.getType().trim();
        if (!THANK_TYPES.contains(type)) {
            throw new BizException(400, "不支持的感谢类型");
        }
        if (req != null && req.getMessage() != null && req.getMessage().length() > 200) {
            throw new BizException(400, "留言最多 200 个字");
        }
        long dup = thanksMapper.selectCount(new LambdaQueryWrapper<Thanks>()
                .eq(Thanks::getOrderId, orderId)
                .eq(Thanks::getFromId, uid));
        if (dup > 0) {
            throw new BizException(409, "你已经表达过这份心意了");
        }

        Thanks t = new Thanks();
        t.setOrderId(orderId);
        t.setFromId(uid);
        t.setToId(toId);
        t.setType(type);
        t.setMessage(req == null ? null : req.getMessage());
        t.setCreatedAt(LocalDateTime.now());
        try {
            thanksMapper.insert(t);
        } catch (DuplicateKeyException e) {
            throw new BizException(409, "你已经表达过这份心意了");
        }

        // 互点感谢即结缘（方案 10.6）
        long mutual = thanksMapper.selectCount(new LambdaQueryWrapper<Thanks>()
                .eq(Thanks::getOrderId, orderId)
                .eq(Thanks::getFromId, toId));
        if (mutual > 0) {
            ensureFriendship(uid, toId, o);
        }
        Thanks saved = fillThanks(t);
        pushService.newThanks(saved);
        return saved;
    }

    /** 一单的破冰社交态 */
    public OrderSocialResp orderSocial(Long uid, Long orderId) {
        Order o = requireOrder(orderId);
        Long partnerId = partnerOf(uid, o);
        User me = userMapper.selectById(uid);
        User partner = userMapper.selectById(partnerId);

        OrderSocialResp r = new OrderSocialResp();
        r.setOrderId(orderId);
        r.setPartnerId(partnerId);
        r.setPartnerName(partner == null ? "" : partner.getNickname());
        boolean completed = "已完成".equals(o.getStatus());
        r.setCompleted(completed);

        List<String> myTags = visibleTags(me, o, uid);
        List<String> partnerTags = visibleTags(partner, o, partnerId);
        r.setMyTags(myTags);
        r.setPartnerTags(partnerTags);
        List<String> shared = new ArrayList<>(myTags);
        shared.retainAll(partnerTags);
        r.setSharedTags(shared);

        List<Thanks> thanks = thanksMapper.selectList(new LambdaQueryWrapper<Thanks>()
                .eq(Thanks::getOrderId, orderId)
                .orderByAsc(Thanks::getCreatedAt));
        r.setThanks(fillThanksList(thanks));
        long mine = thanksMapper.selectCount(new LambdaQueryWrapper<Thanks>()
                .eq(Thanks::getOrderId, orderId)
                .eq(Thanks::getFromId, uid));
        r.setCanThanks(completed && mine == 0);

        Friendship f = findFriendship(uid, partnerId);
        r.setAreFriends(f != null);
        r.setFriendSource(f == null ? null : f.getStallName());

        r.setPendingInvite(inviteMapper.selectOne(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getFromId, uid)
                .eq(Invite::getToId, partnerId)
                .eq(Invite::getStatus, STATUS_PENDING)
                .orderByDesc(Invite::getCreatedAt)
                .last("limit 1")));
        r.setReceivedInvite(inviteMapper.selectOne(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getFromId, partnerId)
                .eq(Invite::getToId, uid)
                .eq(Invite::getStatus, STATUS_PENDING)
                .orderByDesc(Invite::getCreatedAt)
                .last("limit 1")));
        return r;
    }

    // ==================== 邀约 ====================

    @Transactional
    public Invite sendInvite(Long uid, InviteReq req) {
        if (req == null || req.getOrderId() == null) {
            throw new BizException(400, "请从带饭完成的订单发起邀约");
        }
        Order o = requireOrder(req.getOrderId());
        if (!"已完成".equals(o.getStatus())) {
            throw new BizException(400, "带饭完成后才能发起邀约");
        }
        Long toId = partnerOf(uid, o);
        if (req.getToId() != null && !req.getToId().equals(toId)) {
            throw new BizException(400, "只能邀请这一单的另一方");
        }
        if (safetyService.isBlocked(uid, toId)) {
            throw new BizException(403, "你们之间已拉黑，无法发起邀约");
        }
        if (findFriendship(uid, toId) != null) {
            throw new BizException(409, "你们已经是好朋友了");
        }
        String type = isBlank(req.getType()) ? "其他" : req.getType().trim();
        if (!INVITE_TYPES.contains(type)) {
            throw new BizException(400, "不支持的邀约类型");
        }
        if (req.getMessage() != null && req.getMessage().length() > 200) {
            throw new BizException(400, "留言最多 200 个字");
        }
        // 同一对用户最多一条待回应邀约（两个方向都算）
        long dup = inviteMapper.selectCount(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getStatus, STATUS_PENDING)
                .and(w -> w.eq(Invite::getFromId, uid).eq(Invite::getToId, toId)
                        .or().eq(Invite::getFromId, toId).eq(Invite::getToId, uid)));
        if (dup > 0) {
            throw new BizException(409, "你们之间已经有一条待回应的邀约了");
        }
        long declined = inviteMapper.selectCount(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getFromId, uid)
                .eq(Invite::getToId, toId)
                .eq(Invite::getStatus, STATUS_DECLINED));
        if (declined > 0) {
            throw new BizException(409, "对方已婉拒过，先别追问啦");
        }

        Invite inv = new Invite();
        inv.setFromId(uid);
        inv.setToId(toId);
        inv.setOrderId(o.getId());
        inv.setType(type);
        inv.setMessage(req.getMessage());
        inv.setStatus(STATUS_PENDING);
        inv.setCreatedAt(LocalDateTime.now());
        try {
            inviteMapper.insert(inv);
        } catch (DuplicateKeyException e) {
            throw new BizException(409, "你们之间已经有一条待回应的邀约了");
        }
        Invite saved = fillInvite(inv);
        pushService.newInvite(saved);
        return saved;
    }

    /** 接受 / 婉拒邀约；接受即结缘 */
    @Transactional
    public Invite respondInvite(Long uid, Long inviteId, boolean accept) {
        Invite inv = inviteMapper.selectById(inviteId);
        if (inv == null) {
            throw new BizException(404, "邀约不存在");
        }
        if (!uid.equals(inv.getToId())) {
            throw new BizException(403, "只有接收方才能回应邀约");
        }
        if (!STATUS_PENDING.equals(inv.getStatus())) {
            throw new BizException(400, "这条邀约已经处理过了");
        }
        if (inv.getCreatedAt() != null
                && inv.getCreatedAt().isBefore(LocalDateTime.now().minusDays(INVITE_EXPIRE_DAYS))) {
            markInviteExpiredAndNotify(inv);
            throw new BizException(400, "邀约已过期");
        }
        if (safetyService.isBlocked(inv.getFromId(), inv.getToId())) {
            throw new BizException(403, "你们之间已拉黑，无法回应邀约");
        }
        String nextStatus = accept ? STATUS_ACCEPTED : STATUS_DECLINED;
        int rows = inviteMapper.update(null, new LambdaUpdateWrapper<Invite>()
                .eq(Invite::getId, inviteId)
                .eq(Invite::getToId, uid)
                .eq(Invite::getStatus, STATUS_PENDING)
                .set(Invite::getStatus, nextStatus));
        if (rows != 1) {
            throw new BizException(409, "这条邀约已经处理过了");
        }
        inv.setStatus(nextStatus);
        if (accept) {
            Order o = inv.getOrderId() == null ? null : orderMapper.selectById(inv.getOrderId());
            ensureFriendship(inv.getFromId(), inv.getToId(), o);
        }
        Invite saved = fillInvite(inv);
        pushService.inviteResult(saved, accept);
        return saved;
    }

    /** 每分钟把超过 7 天未回应的邀约标记为已过期，并通知双方 */
    @Transactional
    @Scheduled(fixedDelay = 60_000)
    @SchedulerLock(name = "sweepInvites", lockAtMostFor = "PT55S")
    public void sweepInvites() {
        expireStaleInvites();
    }

    /** 惰性过期：消息/邀约查询前执行，保证用户立即看到准确状态 */
    public int expireStaleInvites() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(INVITE_EXPIRE_DAYS);
        List<Invite> stale = inviteMapper.selectList(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getStatus, STATUS_PENDING)
                .lt(Invite::getCreatedAt, cutoff));
        int count = 0;
        for (Invite inv : stale) {
            int rows = inviteMapper.update(null, new LambdaUpdateWrapper<Invite>()
                    .eq(Invite::getId, inv.getId())
                    .eq(Invite::getStatus, STATUS_PENDING)
                    .lt(Invite::getCreatedAt, cutoff)
                    .set(Invite::getStatus, STATUS_EXPIRED));
            if (rows != 1) {
                continue;
            }
            inv.setStatus(STATUS_EXPIRED);
            pushService.inviteExpired(fillInvite(inv));
            count++;
        }
        return count;
    }

    /**
     * 过期更新必须独立提交：respondInvite 之后会抛出 400，让外层事务回滚时
     * 不能把「已过期」状态一起回滚掉，同时保证通知只落库一次。
     */
    private void markInviteExpiredAndNotify(Invite inv) {
        requiresNewTx.executeWithoutResult(status -> {
            int rows = inviteMapper.update(null, new LambdaUpdateWrapper<Invite>()
                    .eq(Invite::getId, inv.getId())
                    .eq(Invite::getStatus, STATUS_PENDING)
                    .set(Invite::getStatus, STATUS_EXPIRED));
            if (rows == 1) {
                inv.setStatus(STATUS_EXPIRED);
                pushService.inviteExpired(fillInvite(inv));
            }
        });
    }

    @Transactional
    public Map<String, Object> invitesMine(Long uid, int page, int size) {
        expireStaleInvites();
        int p = Math.max(1, page);
        int s = Math.max(1, Math.min(50, size));
        int offset = (p - 1) * s;
        Map<String, Object> out = new LinkedHashMap<>();

        long receivedTotal = inviteMapper.selectCount(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getToId, uid));
        List<Invite> received = inviteMapper.selectList(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getToId, uid)
                .orderByDesc(Invite::getCreatedAt).orderByDesc(Invite::getId)
                .last("LIMIT " + s + " OFFSET " + offset));
        out.put("received", PageResp.of(fillInvites(received), receivedTotal, p, s));

        long sentTotal = inviteMapper.selectCount(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getFromId, uid));
        List<Invite> sent = inviteMapper.selectList(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getFromId, uid)
                .orderByDesc(Invite::getCreatedAt).orderByDesc(Invite::getId)
                .last("LIMIT " + s + " OFFSET " + offset));
        out.put("sent", PageResp.of(fillInvites(sent), sentTotal, p, s));
        return out;
    }

    // ==================== 好友 / 结缘 ====================

    public FriendsResp friends(Long uid) {
        List<Friendship> list = friendsOf(uid);
        Set<Long> partnerIds = new LinkedHashSet<>();
        for (Friendship f : list) {
            partnerIds.add(f.getUserA().equals(uid) ? f.getUserB() : f.getUserA());
        }
        Map<Long, User> users = batchUsers(partnerIds);
        for (Friendship f : list) {
            Long partnerId = f.getUserA().equals(uid) ? f.getUserB() : f.getUserA();
            User partner = users.get(partnerId);
            f.setPartnerId(partnerId);
            f.setPartnerName(partner == null ? "" : partner.getNickname());
        }
        FriendsResp resp = new FriendsResp();
        resp.setCount(list.size());
        resp.setFriends(list);
        return resp;
    }

    @Transactional
    public MessagesResp messages(Long uid, int page, int size) {
        expireStaleInvites();
        int p = Math.max(1, page);
        int s = Math.max(1, Math.min(50, size));
        int offset = (p - 1) * s;
        MessagesResp resp = new MessagesResp();

        long receivedTotal = inviteMapper.selectCount(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getToId, uid));
        List<Invite> received = inviteMapper.selectList(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getToId, uid)
                .orderByDesc(Invite::getCreatedAt).orderByDesc(Invite::getId)
                .last("LIMIT " + s + " OFFSET " + offset));
        resp.setInvitesReceived(PageResp.of(fillInvites(received), receivedTotal, p, s));

        long sentTotal = inviteMapper.selectCount(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getFromId, uid));
        List<Invite> sent = inviteMapper.selectList(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getFromId, uid)
                .orderByDesc(Invite::getCreatedAt).orderByDesc(Invite::getId)
                .last("LIMIT " + s + " OFFSET " + offset));
        resp.setInvitesSent(PageResp.of(fillInvites(sent), sentTotal, p, s));

        long thanksTotal = thanksMapper.selectCount(new LambdaQueryWrapper<Thanks>()
                .eq(Thanks::getToId, uid));
        List<Thanks> thanks = thanksMapper.selectList(new LambdaQueryWrapper<Thanks>()
                .eq(Thanks::getToId, uid)
                .orderByDesc(Thanks::getCreatedAt).orderByDesc(Thanks::getId)
                .last("LIMIT " + s + " OFFSET " + offset));
        resp.setThanksReceived(PageResp.of(fillThanksList(thanks), thanksTotal, p, s));

        long pending = inviteMapper.selectCount(new LambdaQueryWrapper<Invite>()
                .eq(Invite::getToId, uid)
                .eq(Invite::getStatus, STATUS_PENDING));
        resp.setPendingCount((int) pending);
        resp.setFriendCount((int) friendsCount(uid));
        return resp;
    }

    private long friendsCount(Long uid) {
        return friendshipMapper.selectCount(new LambdaQueryWrapper<Friendship>()
                .and(w -> w.eq(Friendship::getUserA, uid).or().eq(Friendship::getUserB, uid)));
    }

    // ==================== 资料 / 可见性 ====================

    /** 保存我的标签与可见性；返回最新用户 */
    @Transactional
    public User updateProfile(Long uid, com.shunlu.dto.ProfileReq req) {
        User u = userMapper.selectById(uid);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        if (req.getTags() != null) {
            List<String> clean = new ArrayList<>();
            for (String t : req.getTags()) {
                String s = t == null ? "" : t.trim();
                if (s.isEmpty()) {
                    throw new BizException(400, "兴趣标签不能为空");
                }
                if (s.length() > 20) {
                    throw new BizException(400, "单个兴趣标签最多 20 个字");
                }
                if (!clean.contains(s)) {
                    clean.add(s);
                }
            }
            if (clean.size() > 5) {
                throw new BizException(400, "兴趣标签最多选 5 个");
            }
            u.setTags(writeTags(clean));
        }
        if (req.getTagVisibility() != null) {
            String vis = req.getTagVisibility().trim();
            if (!VISIBILITIES.contains(vis)) {
                throw new BizException(400, "标签可见性只能是 always / after / never");
            }
            u.setTagVisibility(vis);
        }
        if (req.getBio() != null) {
            if (req.getBio().length() > 200) {
                throw new BizException(400, "简介最多 200 个字");
            }
            u.setBio(req.getBio());
        }
        if (req.getNickname() != null && !req.getNickname().trim().isEmpty()) {
            String nickname = req.getNickname().trim();
            if (nickname.length() > 20) {
                throw new BizException(400, "昵称最多 20 个字");
            }
            long dup = userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .eq(User::getNickname, nickname)
                    .ne(User::getId, uid));
            if (dup > 0) {
                throw new BizException(409, "昵称已被占用");
            }
            u.setNickname(nickname);
        }
        try {
            userMapper.updateById(u);
        } catch (DuplicateKeyException e) {
            throw new BizException(409, "昵称已被占用");
        }
        return u;
    }

    // ==================== 内部工具 ====================

    private Order requireOrder(Long orderId) {
        Order o = orderMapper.selectById(orderId);
        if (o == null) {
            throw new BizException(404, "订单不存在");
        }
        return o;
    }

    /** 当前用户在这一单里的另一方 */
    private Long partnerOf(Long uid, Order o) {
        if (uid.equals(o.getBuyerId())) {
            if (o.getRunnerId() == null) {
                throw new BizException(400, "这一单还没有人接，暂时无法破冰");
            }
            return o.getRunnerId();
        }
        if (uid.equals(o.getRunnerId())) {
            return o.getBuyerId();
        }
        throw new BizException(403, "无权查看该订单");
    }

    /**
     * 按可见性决定是否对另一方披露标签。
     * always 全程可见；after 完成后可见（下单方可用订单开关对本单关闭）；never 不展示。
     */
    private List<String> visibleTags(User u, Order o, Long userId) {
        if (u == null) {
            return new ArrayList<>();
        }
        // 下单方对本单单独关闭展示：显式决定优先于全局设置（方案 10.4）
        if (userId.equals(o.getBuyerId()) && Boolean.FALSE.equals(o.getShowTagsAfter())) {
            return new ArrayList<>();
        }
        String vis = isBlank(u.getTagVisibility()) ? "after" : u.getTagVisibility();
        if ("never".equals(vis)) {
            return new ArrayList<>();
        }
        if ("after".equals(vis) && !"已完成".equals(o.getStatus())) {
            return new ArrayList<>();
        }
        return parseTags(u.getTags());
    }

    private List<Friendship> friendsOf(Long uid) {
        return friendshipMapper.selectList(new LambdaQueryWrapper<Friendship>()
                .and(w -> w.eq(Friendship::getUserA, uid).or().eq(Friendship::getUserB, uid))
                .orderByDesc(Friendship::getCreatedAt));
    }

    private Friendship findFriendship(Long a, Long b) {
        if (a == null || b == null) {
            return null;
        }
        long low = Math.min(a, b);
        long high = Math.max(a, b);
        return friendshipMapper.selectOne(new LambdaQueryWrapper<Friendship>()
                .eq(Friendship::getUserA, low)
                .eq(Friendship::getUserB, high));
    }

    /** 建立好友关系；已存在则直接返回，保证幂等 */
    private Friendship ensureFriendship(Long a, Long b, Order o) {
        Friendship exist = findFriendship(a, b);
        if (exist != null) {
            return exist;
        }
        Friendship f = new Friendship();
        f.setUserA(Math.min(a, b));
        f.setUserB(Math.max(a, b));
        f.setOrderId(o == null ? null : o.getId());
        f.setStallName(stallLabel(o));
        f.setCreatedAt(LocalDateTime.now());
        try {
            friendshipMapper.insert(f);
        } catch (DuplicateKeyException e) {
            // 并发下另一方已建立关系：保持幂等，不重复推送
            return findFriendship(a, b);
        }
        pushService.newFriend(a, b, f.getOrderId(), f.getStallName());
        pushService.newFriend(b, a, f.getOrderId(), f.getStallName());
        return f;
    }

    /** 结缘来源文案：一食堂 · 黄焖鸡米饭 */
    private String stallLabel(Order o) {
        if (o == null || o.getStallId() == null) {
            return "带饭";
        }
        Stall s = stallMapper.selectById(o.getStallId());
        if (s == null) {
            return "带饭";
        }
        return s.getCanteen() + " · " + s.getName();
    }

    private Thanks fillThanks(Thanks t) {
        if (t == null) {
            return null;
        }
        return fillThanksList(new ArrayList<>(List.of(t))).get(0);
    }

    private List<Thanks> fillThanksList(List<Thanks> list) {
        if (list == null || list.isEmpty()) {
            return list == null ? new ArrayList<>() : list;
        }
        Set<Long> userIds = new LinkedHashSet<>();
        for (Thanks t : list) {
            if (t.getFromId() != null) {
                userIds.add(t.getFromId());
            }
            if (t.getToId() != null) {
                userIds.add(t.getToId());
            }
        }
        Map<Long, User> users = batchUsers(userIds);
        for (Thanks t : list) {
            User from = users.get(t.getFromId());
            User to = users.get(t.getToId());
            t.setFromName(from == null ? "" : from.getNickname());
            t.setToName(to == null ? "" : to.getNickname());
        }
        return list;
    }

    private List<Invite> fillInvites(List<Invite> list) {
        if (list == null || list.isEmpty()) {
            return list == null ? new ArrayList<>() : list;
        }
        Set<Long> userIds = new LinkedHashSet<>();
        Set<Long> orderIds = new LinkedHashSet<>();
        for (Invite i : list) {
            if (i.getFromId() != null) {
                userIds.add(i.getFromId());
            }
            if (i.getToId() != null) {
                userIds.add(i.getToId());
            }
            if (i.getOrderId() != null) {
                orderIds.add(i.getOrderId());
            }
        }
        Map<Long, User> users = batchUsers(userIds);
        Map<Long, Order> orders = new LinkedHashMap<>();
        if (!orderIds.isEmpty()) {
            for (Order o : orderMapper.selectBatchIds(orderIds)) {
                orders.put(o.getId(), o);
            }
        }
        Set<Long> stallIds = new LinkedHashSet<>();
        for (Order o : orders.values()) {
            if (o.getStallId() != null) {
                stallIds.add(o.getStallId());
            }
        }
        Map<Long, Stall> stalls = batchStalls(stallIds);
        for (Invite i : list) {
            User from = users.get(i.getFromId());
            User to = users.get(i.getToId());
            i.setFromName(from == null ? "" : from.getNickname());
            i.setToName(to == null ? "" : to.getNickname());
            Order o = i.getOrderId() == null ? null : orders.get(i.getOrderId());
            if (o != null && o.getStallId() != null) {
                Stall s = stalls.get(o.getStallId());
                if (s != null) {
                    i.setStallName(s.getName());
                    i.setCanteen(s.getCanteen());
                }
            }
        }
        return list;
    }

    private Map<Long, User> batchUsers(Set<Long> ids) {
        Map<Long, User> users = new LinkedHashMap<>();
        if (ids == null || ids.isEmpty()) {
            return users;
        }
        for (User u : userMapper.selectBatchIds(ids)) {
            users.put(u.getId(), u);
        }
        return users;
    }

    private Map<Long, Stall> batchStalls(Set<Long> ids) {
        Map<Long, Stall> stalls = new LinkedHashMap<>();
        if (ids == null || ids.isEmpty()) {
            return stalls;
        }
        for (Stall s : stallMapper.selectBatchIds(ids)) {
            stalls.put(s.getId(), s);
        }
        return stalls;
    }

    private Invite fillInvite(Invite i) {
        if (i == null) {
            return null;
        }
        User from = i.getFromId() == null ? null : userMapper.selectById(i.getFromId());
        User to = i.getToId() == null ? null : userMapper.selectById(i.getToId());
        i.setFromName(from == null ? "" : from.getNickname());
        i.setToName(to == null ? "" : to.getNickname());
        if (i.getOrderId() != null) {
            Order o = orderMapper.selectById(i.getOrderId());
            if (o != null && o.getStallId() != null) {
                Stall s = stallMapper.selectById(o.getStallId());
                if (s != null) {
                    i.setStallName(s.getName());
                    i.setCanteen(s.getCanteen());
                }
            }
        }
        return i;
    }

    /** 用户表里的 tags 是 JSON 数组字符串 */
    private List<String> parseTags(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            List<String> list = objectMapper.readValue(json,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String writeTags(List<String> tags) {
        try {
            Set<String> unique = new LinkedHashSet<>(tags == null ? List.of() : tags);
            return objectMapper.writeValueAsString(new ArrayList<>(unique));
        } catch (Exception e) {
            return "[]";
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
