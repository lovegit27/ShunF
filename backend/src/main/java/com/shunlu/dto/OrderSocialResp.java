package com.shunlu.dto;

import com.shunlu.entity.Invite;
import com.shunlu.entity.Thanks;
import lombok.Data;

import java.util.List;

/**
 * 一单的「破冰」社交态：感谢、双方标签（受可见性约束）、好友关系、待回应邀约。
 */
@Data
public class OrderSocialResp {

    private Long orderId;

    private Long partnerId;

    private String partnerName;

    /** 订单是否已完成（未完成不进入破冰环节） */
    private boolean completed;

    /** 我的标签；按可见性决定是否返回，隐藏时为空 */
    private List<String> myTags;

    /** 对方标签；按可见性决定是否返回，隐藏时为空 */
    private List<String> partnerTags;

    /** 共同爱好 */
    private List<String> sharedTags;

    /** 本单的感谢记录（双方） */
    private List<Thanks> thanks;

    /** 我是否还能表达感谢 */
    private boolean canThanks;

    private boolean areFriends;

    /** 结缘来源，如「一食堂 · 黄焖鸡米饭」 */
    private String friendSource;

    /** 我发出的、仍待回应的邀约 */
    private Invite pendingInvite;

    /** 对方发来的、仍待我回应的邀约 */
    private Invite receivedInvite;
}
