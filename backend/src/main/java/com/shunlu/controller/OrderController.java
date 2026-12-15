package com.shunlu.controller;

import com.shunlu.common.Result;
import com.shunlu.dto.CancelReq;
import com.shunlu.dto.ConfirmReq;
import com.shunlu.dto.PageResp;
import com.shunlu.dto.PostOrderReq;
import com.shunlu.entity.Order;
import com.shunlu.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** 发单 */
    @PostMapping
    public Result<Order> create(@RequestAttribute("uid") Long uid, @Valid @RequestBody PostOrderReq req) {
        return Result.ok(orderService.create(uid, req));
    }

    /** 公告板：同栋同性、60 分钟内、未被拉黑的待接单；分页 */
    @GetMapping("/nearby")
    public Result<PageResp<Order>> nearby(@RequestAttribute("uid") Long uid,
                                          @RequestParam(defaultValue = "false") boolean expand,
                                          @RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        return Result.ok(orderService.nearby(uid, expand, page, size));
    }

    /** 我的单（分页） */
    @GetMapping("/mine")
    public Result<PageResp<Order>> mine(@RequestAttribute("uid") Long uid,
                                        @RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "20") int size,
                                        @RequestParam(defaultValue = "false") boolean activeBuyerOnly) {
        return Result.ok(orderService.mine(uid, page, size, activeBuyerOnly));
    }

    @GetMapping("/{id}")
    public Result<Order> detail(@RequestAttribute("uid") Long uid, @PathVariable Long id) {
        return Result.ok(orderService.detail(uid, id));
    }

    /** 抢单 */
    @PostMapping("/{id}/accept")
    public Result<Order> accept(@RequestAttribute("uid") Long uid, @PathVariable Long id) {
        return Result.ok(orderService.accept(uid, id));
    }

    /** 标记送达 */
    @PostMapping("/{id}/deliver")
    public Result<Order> deliver(@RequestAttribute("uid") Long uid, @PathVariable Long id) {
        return Result.ok(orderService.deliver(uid, id));
    }

    /** 确认收货 */
    @PostMapping("/{id}/confirm")
    public Result<Order> confirm(@RequestAttribute("uid") Long uid,
                                 @PathVariable Long id,
                                 @Valid @RequestBody(required = false) ConfirmReq req) {
        return Result.ok(orderService.confirm(uid, id, req == null ? null : req.getActualPrice()));
    }

    /** 取消订单 / 取消接单 */
    @PostMapping("/{id}/cancel")
    public Result<Order> cancel(@RequestAttribute("uid") Long uid,
                                @PathVariable Long id,
                                @Valid @RequestBody(required = false) CancelReq req) {
        return Result.ok(orderService.cancel(uid, id, req == null ? null : req.getReason()));
    }
}
