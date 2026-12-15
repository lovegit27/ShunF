package com.shunlu.dto;

import com.shunlu.entity.Invite;
import com.shunlu.entity.Thanks;
import lombok.Data;

import java.util.List;

/**
 * 消息中心：邀约与感谢的聚合。
 */
@Data
public class MessagesResp {

    private List<Invite> invitesReceived;

    private List<Invite> invitesSent;

    private List<Thanks> thanksReceived;

    /** 待我回应的邀约数，用于 tab 角标 */
    private int pendingCount;

    private int friendCount;
}
