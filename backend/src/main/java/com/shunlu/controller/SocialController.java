package com.shunlu.controller;

import com.shunlu.common.Result;
import com.shunlu.dto.FriendsResp;
import com.shunlu.dto.InviteReq;
import com.shunlu.dto.MessagesResp;
import com.shunlu.dto.OrderSocialResp;
import com.shunlu.dto.ThanksReq;
import com.shunlu.entity.Invite;
import com.shunlu.entity.Thanks;
import com.shunlu.service.SocialService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 破冰相关接口：感谢 / 标签 / 邀约 / 好友 / 消息。
 */
@RestController
@RequestMapping("/api")
public class SocialController {

    private final SocialService socialService;

    public SocialController(SocialService socialService) {
        this.socialService = socialService;
    }

    /** 表达感谢 / 点赞 / 请喝奶茶（仅已完成订单） */
    @PostMapping("/orders/{id}/thanks")
    public Result<Thanks> thanks(@RequestAttribute("uid") Long uid,
                                 @PathVariable Long id,
                                 @Valid @RequestBody(required = false) ThanksReq req) {
        return Result.ok(socialService.sendThanks(uid, id, req));
    }

    /** 一单的破冰社交态：双方标签、感谢记录、好友关系、待回应邀约 */
    @GetMapping("/orders/{id}/social")
    public Result<OrderSocialResp> social(@RequestAttribute("uid") Long uid, @PathVariable Long id) {
        return Result.ok(socialService.orderSocial(uid, id));
    }

    /** 发起邀约 */
    @PostMapping("/invites")
    public Result<Invite> invite(@RequestAttribute("uid") Long uid, @Valid @RequestBody InviteReq req) {
        return Result.ok(socialService.sendInvite(uid, req));
    }

    /** 我收到 / 我发出的邀约（分页） */
    @GetMapping("/invites/mine")
    public Result<Map<String, Object>> myInvites(@RequestAttribute("uid") Long uid,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return Result.ok(socialService.invitesMine(uid, page, size));
    }

    /** 接受邀约（即结缘） */
    @PostMapping("/invites/{id}/accept")
    public Result<Invite> acceptInvite(@RequestAttribute("uid") Long uid, @PathVariable Long id) {
        return Result.ok(socialService.respondInvite(uid, id, true));
    }

    /** 婉拒邀约：不显示负面、不追问 */
    @PostMapping("/invites/{id}/decline")
    public Result<Invite> declineInvite(@RequestAttribute("uid") Long uid, @PathVariable Long id) {
        return Result.ok(socialService.respondInvite(uid, id, false));
    }

    /** 通过带饭认识的朋友（私密统计） */
    @GetMapping("/friends/mine")
    public Result<FriendsResp> myFriends(@RequestAttribute("uid") Long uid) {
        return Result.ok(socialService.friends(uid));
    }

    /** 消息中心：邀约与感谢聚合（三类列表分页） */
    @GetMapping("/messages/mine")
    public Result<MessagesResp> myMessages(@RequestAttribute("uid") Long uid,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return Result.ok(socialService.messages(uid, page, size));
    }
}
