package com.shunlu.dto;

import com.shunlu.entity.User;
import lombok.Data;

@Data
public class AuthResp {

    private String token;
    private User user;

    public AuthResp() {
    }

    public AuthResp(String token, User user) {
        this.token = token;
        this.user = user;
    }
}
