package com.shunlu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class RegisterReq {

    @NotBlank(message = "昵称不能为空")
    @Size(max = 20, message = "昵称最多 20 个字")
    private String nickname;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 72, message = "密码长度需为 8-72 位")
    private String password;

    /** 男 / 女 */
    @NotBlank(message = "性别不能为空")
    private String gender;

    /** 楼栋，如 3栋 */
    @NotBlank(message = "楼栋不能为空")
    private String building;

    /** 宿舍号，如 512 */
    @NotBlank(message = "宿舍号不能为空")
    @Pattern(regexp = "\\d{3,5}", message = "宿舍号格式不正确，如 512")
    private String room;

    @Size(max = 200, message = "简介最多 200 个字")
    private String bio;

    /** 兴趣标签，如 ["王者荣耀","健身"] */
    @Size(max = 5, message = "兴趣标签最多选 5 个")
    private List<@NotBlank(message = "兴趣标签不能为空") @Size(max = 20, message = "单个兴趣标签最多 20 个字") String> tags;

    /** always / after / never */
    private String tagVisibility;
}
