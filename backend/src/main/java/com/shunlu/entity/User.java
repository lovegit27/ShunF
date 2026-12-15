package com.shunlu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("users")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String nickname;

    /** 密码哈希，序列化时忽略，避免泄露 */
    @JsonIgnore
    private String password;

    /** 男 / 女 */
    private String gender;

    /** 楼栋，如 3栋 */
    private String building;

    /** 宿舍号，如 512 */
    private String room;

    private String bio;

    /** 兴趣标签 JSON 数组字符串，如 ["王者荣耀","健身"] */
    private String tags;

    /** always / after / never */
    private String tagVisibility;

    private LocalDateTime createdAt;
}
