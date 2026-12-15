package com.shunlu.dto;

import lombok.Data;

import java.util.List;

/**
 * 修改自己的资料 / 兴趣标签可见性（我的-设置）。
 */
@Data
public class ProfileReq {

    private String nickname;

    private String bio;

    /** 兴趣标签，最多 5 个 */
    private List<String> tags;

    /** always / after / never */
    private String tagVisibility;
}
