package com.shunlu.dto;

import com.shunlu.entity.Invite;
import com.shunlu.entity.Thanks;
import lombok.Data;

/**
 * 消息中心：邀约与感谢的聚合（三类列表均分页）。
 */
@Data
public class MessagesResp {

    private PageResp<Invite> invitesReceived;

    private PageResp<Invite> invitesSent;

    private PageResp<Thanks> thanksReceived;

    /** 待我回应的邀约数，用于 tab 角标 */
    private int pendingCount;

    private int friendCount;
}
