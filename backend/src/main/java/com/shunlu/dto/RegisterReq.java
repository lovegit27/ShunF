package com.shunlu.dto;

import lombok.Data;

import java.util.List;

@Data
public class RegisterReq {

    private String nickname;
    private String password;

    /** 男 / 女 */
    private String gender;

    /** 楼栋，如 3栋 */
    private String building;

    /** 宿舍号，如 512 */
    private String room;

    private String bio;

    /** 兴趣标签，如 ["王者荣耀","健身"] */
    private List<String> tags;

    /** always / after / never */
    private String tagVisibility;
}
