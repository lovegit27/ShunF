package com.shunlu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 修改自己的资料 / 兴趣标签可见性（我的-设置）。
 */
@Data
public class ProfileReq {

    @Size(max = 20, message = "昵称最多 20 个字")
    private String nickname;

    @Size(max = 200, message = "简介最多 200 个字")
    private String bio;

    /** 兴趣标签，最多 5 个 */
    @Size(max = 5, message = "兴趣标签最多选 5 个")
    private List<@NotBlank(message = "兴趣标签不能为空") @Size(max = 20, message = "单个兴趣标签最多 20 个字") String> tags;

    /** always / after / never */
    private String tagVisibility;
}
