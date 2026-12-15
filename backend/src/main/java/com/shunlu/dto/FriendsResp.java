package com.shunlu.dto;

import com.shunlu.entity.Friendship;
import lombok.Data;

import java.util.List;

/**
 * 好友与「结缘」统计：私密、故事化，不做排行。
 */
@Data
public class FriendsResp {

    /** 通过带饭认识的朋友数量 */
    private int count;

    private List<Friendship> friends;
}
