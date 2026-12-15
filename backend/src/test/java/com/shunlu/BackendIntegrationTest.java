package com.shunlu;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shunlu.common.BizException;
import com.shunlu.dto.InviteReq;
import com.shunlu.dto.PostOrderReq;
import com.shunlu.dto.RegisterReq;
import com.shunlu.dto.ThanksReq;
import com.shunlu.entity.Order;
import com.shunlu.entity.User;
import com.shunlu.service.AuthService;
import com.shunlu.service.OrderService;
import com.shunlu.service.SocialService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BackendIntegrationTest {

    private static final String PASSWORD = "pass1234";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private AuthService authService;
    @Autowired
    private OrderService orderService;
    @Autowired
    private SocialService socialService;

    @BeforeEach
    void cleanDatabase() {
        for (String table : List.of("thanks", "reports", "blocks", "no_shows", "friendships",
                "invites", "notifications", "orders", "users")) {
            jdbc.update("DELETE FROM " + table);
        }
    }

    // ---------- 输入校验 ----------

    @Test
    void invalidInputsReturn400InsteadOf500() throws Exception {
        JsonNode shortPw = postJson("/api/auth/register", null,
                "{\"nickname\":\"短密码\",\"password\":\"1234\",\"gender\":\"男\",\"building\":\"3栋\",\"room\":\"512\"}");
        assertEquals(400, shortPw.get("code").asInt());

        JsonNode longPw = postJson("/api/auth/register", null,
                "{\"nickname\":\"长密码\",\"password\":\"" + "x".repeat(73)
                        + "\",\"gender\":\"男\",\"building\":\"3栋\",\"room\":\"512\"}");
        assertEquals(400, longPw.get("code").asInt());

        JsonNode registered = postJson("/api/auth/register", null,
                "{\"nickname\":\"校验用户\",\"password\":\"" + PASSWORD
                        + "\",\"gender\":\"男\",\"building\":\"3栋\",\"room\":\"512\"}");
        assertEquals(0, registered.get("code").asInt());
        String token = registered.get("data").get("token").asText();
        long uid = registered.get("data").get("user").get("id").asLong();

        assertEquals(400, postJson("/api/orders", token,
                "{\"stallId\":1,\"items\":\"饭\",\"estPrice\":-1,\"room\":\"512\"}").get("code").asInt());
        assertEquals(400, postJson("/api/orders", token,
                "{\"stallId\":1,\"items\":\"饭\",\"estPrice\":10,\"room\":\"abc\"}").get("code").asInt());
        assertEquals(400, postJson("/api/orders", token,
                "{\"stallId\":1,\"items\":\"" + "饭".repeat(256) + "\",\"estPrice\":10}").get("code").asInt());
        assertEquals(400, postJson("/api/orders", token,
                "{\"stallId\":1,\"items\":\"饭\",\"estPrice\":10,\"remark\":\"" + "备".repeat(256) + "\"}")
                .get("code").asInt());
        assertEquals(400, postJson("/api/orders", token,
                "{\"stallId\":99999,\"items\":\"饭\",\"estPrice\":10}").get("code").asInt());

        User runner = register("校验骑手", "男", "3栋", "608");
        Order order = createOrder(uid, 1L, "饭");
        orderService.accept(runner.getId(), order.getId());
        orderService.deliver(runner.getId(), order.getId());
        assertEquals(400, postJson("/api/orders/" + order.getId() + "/confirm", token,
                "{\"actualPrice\":-1}").get("code").asInt());
    }

    // ---------- 并发唯一约束 ----------

    @Test
    void concurrentDuplicateNicknameAllowsOnlyOneAccount() throws Exception {
        List<Object> results = runPair(
                () -> register("并发昵称", "男", "3栋", "512"),
                () -> register("并发昵称", "男", "3栋", "512"));
        assertOneSuccessOneConflict(results);
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE nickname = '并发昵称'", Integer.class));
    }

    @Test
    void concurrentAcceptHasOnlyOneWinner() throws Exception {
        User buyer = register("抢单买家", "男", "3栋", "512");
        User runnerA = register("抢单甲", "男", "3栋", "601");
        User runnerB = register("抢单乙", "男", "3栋", "602");
        Order order = createOrder(buyer.getId(), 1L, "香锅");

        List<Object> results = runPair(
                () -> orderService.accept(runnerA.getId(), order.getId()),
                () -> orderService.accept(runnerB.getId(), order.getId()));
        assertOneSuccessOneConflict(results);
        Order saved = orderService.detail(buyer.getId(), order.getId());
        assertEquals("已接单", saved.getStatus());
        assertNotNull(saved.getRunnerId());
    }

    @Test
    void concurrentThanksAndInvitesAreGuardedByUniqueConstraints() throws Exception {
        User buyer = register("社交买家", "男", "3栋", "512");
        User runner = register("社交骑手", "男", "3栋", "608");
        Order order = completeOrder(buyer, runner, 1L);

        ThanksReq thanks = new ThanksReq();
        thanks.setType("感谢");
        List<Object> thanksResults = runPair(
                () -> socialService.sendThanks(buyer.getId(), order.getId(), thanks),
                () -> socialService.sendThanks(buyer.getId(), order.getId(), thanks));
        assertOneSuccessOneConflict(thanksResults);
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM thanks WHERE order_id = ?", Integer.class, order.getId()));

        InviteReq inviteA = new InviteReq();
        inviteA.setOrderId(order.getId());
        inviteA.setType("开黑");
        InviteReq inviteB = new InviteReq();
        inviteB.setOrderId(order.getId());
        inviteB.setType("约饭");
        List<Object> inviteResults = runPair(
                () -> socialService.sendInvite(buyer.getId(), inviteA),
                () -> socialService.sendInvite(runner.getId(), inviteB));
        assertOneSuccessOneConflict(inviteResults);
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM invites WHERE status = '待回应'", Integer.class));

        // 顺序反向再发也应命中同一对唯一约束
        BizException reverse = assertThrows(BizException.class,
                () -> socialService.sendInvite(buyer.getId(), inviteA));
        assertEquals(409, reverse.getCode());
    }

    @Test
    void concurrentDeliverAndCancelLeaveConsistentState() throws Exception {
        for (int i = 0; i < 5; i++) {
            User buyer = register("竞争买家" + i, "男", "3栋", "512");
            User runner = register("竞争骑手" + i, "男", "3栋", "608");
            Order order = createOrder(buyer.getId(), 1L, "竞争单" + i);
            orderService.accept(runner.getId(), order.getId());

            List<Object> results = runPair(
                    () -> orderService.deliver(runner.getId(), order.getId()),
                    () -> orderService.cancel(buyer.getId(), order.getId(), "临时有事"));
            long successes = results.stream().filter(r -> !(r instanceof Throwable)).count();
            assertEquals(1, successes, "送达与取消只能有一个成功");
            Throwable failure = results.stream()
                    .filter(r -> r instanceof Throwable)
                    .map(r -> (Throwable) r)
                    .findFirst()
                    .orElseThrow();
            assertInstanceOf(BizException.class, failure);

            Order saved = orderService.detail(buyer.getId(), order.getId());
            if ("已送达".equals(saved.getStatus())) {
                assertNotNull(saved.getDeliveredAt());
                assertNull(saved.getCancelReason());
                assertEquals(0, jdbc.queryForObject(
                        "SELECT COUNT(*) FROM no_shows WHERE order_id = ?", Integer.class, order.getId()));
            } else {
                assertEquals("已取消", saved.getStatus());
                assertNull(saved.getDeliveredAt());
                assertNotNull(saved.getCancelReason());
                assertEquals(1, jdbc.queryForObject(
                        "SELECT COUNT(*) FROM no_shows WHERE order_id = ?", Integer.class, order.getId()));
            }
        }
    }

    // ---------- 状态机 / 隐私 / 破冰 ----------

    @Test
    void orderStateMachinePrivacyAndSocialFlow() throws Exception {
        User buyer = register("流程买家", "男", "3栋", "512");
        User runner = register("流程骑手", "男", "3栋", "608");
        User female = register("异性路人", "女", "7栋", "701");
        User maleOther = register("同性别路人", "男", "4栋", "402");
        Order order = createOrder(buyer.getId(), 1L, "麻辣香锅");

        assertThrows403(() -> orderService.detail(female.getId(), order.getId()));
        Order strangerView = orderService.detail(maleOther.getId(), order.getId());
        assertEquals("5楼", strangerView.getRoom());
        assertEquals("512", orderService.detail(buyer.getId(), order.getId()).getRoom());

        assertEquals(400, assertThrows(BizException.class,
                () -> orderService.accept(buyer.getId(), order.getId())).getCode());

        orderService.accept(runner.getId(), order.getId());
        assertEquals(403, assertThrows(BizException.class,
                () -> orderService.cancel(maleOther.getId(), order.getId(), "x")).getCode());
        orderService.deliver(runner.getId(), order.getId());
        assertEquals(400, assertThrows(BizException.class,
                () -> orderService.deliver(runner.getId(), order.getId())).getCode());
        assertEquals(403, assertThrows(BizException.class,
                () -> orderService.confirm(runner.getId(), order.getId(), BigDecimal.TEN)).getCode());
        Order done = orderService.confirm(buyer.getId(), order.getId(), new BigDecimal("20.00"));
        assertEquals("已完成", done.getStatus());
        assertEquals(0, new BigDecimal("20.00").compareTo(done.getActualPrice()));
        assertNotNull(done.getFinishedAt());
        assertEquals(400, assertThrows(BizException.class,
                () -> orderService.cancel(buyer.getId(), order.getId(), "x")).getCode());

        ThanksReq thanks = new ThanksReq();
        thanks.setType("感谢");
        socialService.sendThanks(buyer.getId(), order.getId(), thanks);
        assertEquals(409, assertThrows(BizException.class,
                () -> socialService.sendThanks(buyer.getId(), order.getId(), thanks)).getCode());

        InviteReq invite = new InviteReq();
        invite.setOrderId(order.getId());
        invite.setType("开黑");
        var sent = socialService.sendInvite(buyer.getId(), invite);
        assertEquals("待回应", sent.getStatus());
        var accepted = socialService.respondInvite(runner.getId(), sent.getId(), true);
        assertEquals("已接受", accepted.getStatus());
        assertEquals(1, socialService.friends(buyer.getId()).getCount());
        assertEquals(409, assertThrows(BizException.class,
                () -> socialService.sendInvite(buyer.getId(), invite)).getCode());

        // 互谢在已有好友关系时保持幂等，不重复插入
        socialService.sendThanks(runner.getId(), order.getId(), thanks);
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM friendships WHERE user_a = ? AND user_b = ?",
                Integer.class, Math.min(buyer.getId(), runner.getId()), Math.max(buyer.getId(), runner.getId())));
    }

    @Test
    void runnerCancelReturnsToPendingAndRecordsNoShow() {
        User buyer = register("取消买家", "男", "3栋", "512");
        User runner = register("取消骑手", "男", "3栋", "608");
        Order order = createOrder(buyer.getId(), 1L, "黄焖鸡");
        orderService.accept(runner.getId(), order.getId());

        Order canceledByRunner = orderService.cancel(runner.getId(), order.getId(), "不去了");
        assertEquals("待接单", canceledByRunner.getStatus());
        assertNull(canceledByRunner.getRunnerId());
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM no_shows WHERE user_id = ? AND role = 'runner'",
                Integer.class, runner.getId()));

        orderService.accept(runner.getId(), order.getId());
        Order canceledByBuyer = orderService.cancel(buyer.getId(), order.getId(), "不要了");
        assertEquals("已取消", canceledByBuyer.getStatus());
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM no_shows WHERE user_id = ? AND role = 'buyer'",
                Integer.class, buyer.getId()));
    }

    @Test
    void expiredInviteIsPersistedEvenThoughResponseIs400() throws Exception {
        User buyer = register("过期买家", "男", "3栋", "512");
        User runner = register("过期骑手", "男", "3栋", "608");
        Order order = completeOrder(buyer, runner, 1L);
        InviteReq invite = new InviteReq();
        invite.setOrderId(order.getId());
        invite.setType("自习");
        var sent = socialService.sendInvite(buyer.getId(), invite);

        jdbc.update("UPDATE invites SET created_at = NOW() - INTERVAL 8 DAY WHERE id = ?", sent.getId());
        assertEquals(400, assertThrows(BizException.class,
                () -> socialService.respondInvite(runner.getId(), sent.getId(), true)).getCode());
        assertEquals("已过期", jdbc.queryForObject(
                "SELECT status FROM invites WHERE id = ?", String.class, sent.getId()));
        assertEquals(2, jdbc.queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE type = 'invite.expired'", Integer.class));
    }

    @Test
    void staleOrderSweepMarksOnlyStillPendingOrders() {
        User buyer = register("超时买家", "男", "3栋", "512");
        User runner = register("超时骑手", "男", "3栋", "608");
        Order stale = createOrder(buyer.getId(), 1L, "超时单");
        jdbc.update("UPDATE orders SET created_at = NOW() - INTERVAL 61 MINUTE WHERE id = ?", stale.getId());
        Order taken = createOrder(buyer.getId(), 1L, "已被接");
        orderService.accept(runner.getId(), taken.getId());
        jdbc.update("UPDATE orders SET created_at = NOW() - INTERVAL 61 MINUTE WHERE id = ?", taken.getId());

        orderService.expireStale();

        assertEquals("已下架", jdbc.queryForObject(
                "SELECT status FROM orders WHERE id = ?", String.class, stale.getId()));
        assertEquals("已接单", jdbc.queryForObject(
                "SELECT status FROM orders WHERE id = ?", String.class, taken.getId()));
    }

    // ---------- 工具 ----------

    private User register(String nickname, String gender, String building, String room) {
        RegisterReq req = new RegisterReq();
        req.setNickname(nickname);
        req.setPassword(PASSWORD);
        req.setGender(gender);
        req.setBuilding(building);
        req.setRoom(room);
        req.setTags(new ArrayList<>());
        req.setTagVisibility("after");
        return authService.register(req).getUser();
    }

    private Order createOrder(long buyerId, long stallId, String items) {
        PostOrderReq req = new PostOrderReq();
        req.setStallId(stallId);
        req.setItems(items);
        req.setEstPrice(new BigDecimal("18.00"));
        req.setTip(BigDecimal.ZERO);
        req.setRoom("512");
        req.setExpectTime("12:00");
        req.setShowTagsAfter(true);
        return orderService.create(buyerId, req);
    }

    private Order completeOrder(User buyer, User runner, long stallId) {
        Order order = createOrder(buyer.getId(), stallId, "已完成单");
        orderService.accept(runner.getId(), order.getId());
        orderService.deliver(runner.getId(), order.getId());
        return orderService.confirm(buyer.getId(), order.getId(), new BigDecimal("18.00"));
    }

    private JsonNode postJson(String url, String token, String body) throws Exception {
        var builder = post(url).contentType(MediaType.APPLICATION_JSON).content(body);
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        MvcResult result = mockMvc.perform(builder).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private List<Object> runPair(Callable<?> a, Callable<?> b) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Object> fa = pool.submit(() -> invokeAfterLatch(a, ready, start));
            Future<Object> fb = pool.submit(() -> invokeAfterLatch(b, ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS), "并发线程未就绪");
            start.countDown();
            List<Object> out = new ArrayList<>();
            out.add(fa.get(15, TimeUnit.SECONDS));
            out.add(fb.get(15, TimeUnit.SECONDS));
            return out;
        } finally {
            pool.shutdownNow();
        }
    }

    private Object invokeAfterLatch(Callable<?> task, CountDownLatch ready, CountDownLatch start) {
        ready.countDown();
        try {
            start.await(5, TimeUnit.SECONDS);
            return task.call();
        } catch (Throwable t) {
            return t;
        }
    }

    private void assertOneSuccessOneConflict(List<Object> results) {
        long successes = results.stream().filter(r -> !(r instanceof Throwable)).count();
        assertEquals(1, successes, "应只有一个并发请求成功");
        Throwable failure = results.stream()
                .filter(r -> r instanceof Throwable)
                .map(r -> (Throwable) r)
                .findFirst()
                .orElseThrow();
        assertInstanceOf(BizException.class, failure);
        assertEquals(409, ((BizException) failure).getCode());
    }

    private void assertThrows403(Runnable action) {
        BizException e = assertThrows(BizException.class, action::run);
        assertEquals(403, e.getCode());
    }
}
