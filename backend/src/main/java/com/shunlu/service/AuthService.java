package com.shunlu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shunlu.common.BizException;
import com.shunlu.common.PasswordUtil;
import com.shunlu.common.TokenService;
import com.shunlu.dto.AuthResp;
import com.shunlu.dto.LoginReq;
import com.shunlu.dto.RegisterReq;
import com.shunlu.entity.User;
import com.shunlu.mapper.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;
    private final TokenService tokenService;
    private final LoginGuard loginGuard;

    public AuthService(UserMapper userMapper, ObjectMapper objectMapper,
                       TokenService tokenService, LoginGuard loginGuard) {
        this.userMapper = userMapper;
        this.objectMapper = objectMapper;
        this.tokenService = tokenService;
        this.loginGuard = loginGuard;
    }

    @Transactional
    public AuthResp register(RegisterReq req) {
        if (req.getNickname() == null || req.getNickname().trim().isEmpty()) {
            throw new BizException(400, "昵称不能为空");
        }
        String nickname = req.getNickname().trim();
        if (nickname.length() > 20) {
            throw new BizException(400, "昵称最多 20 个字");
        }
        if (req.getPassword() == null || req.getPassword().length() < 8) {
            throw new BizException(400, "密码至少 8 位");
        }
        if (req.getPassword().length() > 72) {
            throw new BizException(400, "密码最多 72 位");
        }
        if (!"男".equals(req.getGender()) && !"女".equals(req.getGender())) {
            throw new BizException(400, "性别只能是男或女");
        }
        if (req.getBuilding() == null || req.getBuilding().trim().isEmpty()) {
            throw new BizException(400, "楼栋不能为空");
        }
        String building = req.getBuilding().trim();
        validateBuilding(req.getGender(), building);
        if (req.getRoom() == null || req.getRoom().trim().isEmpty()) {
            throw new BizException(400, "宿舍号不能为空");
        }
        String room = req.getRoom().trim();
        if (!room.matches("\\d{3,5}")) {
            throw new BizException(400, "宿舍号格式不正确，如 512");
        }
        if (req.getTags() != null && req.getTags().size() > 5) {
            throw new BizException(400, "兴趣标签最多选 5 个");
        }
        if (req.getTagVisibility() != null
                && !List.of("always", "after", "never").contains(req.getTagVisibility())) {
            throw new BizException(400, "标签可见性只能是 always / after / never");
        }
        if (userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getNickname, nickname)) > 0) {
            throw new BizException(409, "昵称已被占用");
        }

        User u = new User();
        u.setNickname(nickname);
        u.setPassword(PasswordUtil.encode(req.getPassword()));
        u.setGender(req.getGender());
        u.setBuilding(building);
        u.setRoom(room);
        u.setBio(req.getBio());
        u.setTags(writeTags(req.getTags()));
        u.setTagVisibility(req.getTagVisibility() == null ? "after" : req.getTagVisibility());
        u.setTokenVersion(0);
        u.setCreatedAt(LocalDateTime.now());
        try {
            userMapper.insert(u);
        } catch (DuplicateKeyException e) {
            throw new BizException(409, "昵称已被占用");
        }
        return new AuthResp(tokenService.create(u.getId(), 0), u);
    }

    private void validateBuilding(String gender, String building) {
        boolean maleBuilding = "3栋".equals(building) || "4栋".equals(building);
        boolean femaleBuilding = "7栋".equals(building) || "8栋".equals(building);
        if ("男".equals(gender) && !maleBuilding) {
            throw new BizException(400, "男生楼栋只能是 3栋 / 4栋");
        }
        if ("女".equals(gender) && !femaleBuilding) {
            throw new BizException(400, "女生楼栋只能是 7栋 / 8栋");
        }
    }

    @Transactional
    public User updateDorm(Long uid, String building, String room) {
        User user = me(uid);
        validateBuilding(user.getGender(), building);
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, uid)
                .set(User::getBuilding, building)
                .set(User::getRoom, room));
        return me(uid);
    }

    public AuthResp login(LoginReq req) {
        if (req.getNickname() == null || req.getPassword() == null) {
            throw new BizException(400, "昵称和密码不能为空");
        }
        String nickname = req.getNickname().trim();
        loginGuard.checkAllowed(nickname);
        User u = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getNickname, nickname));
        if (u == null || !PasswordUtil.matches(req.getPassword(), u.getPassword())) {
            loginGuard.recordFailure(nickname);
            throw new BizException(401, "昵称或密码错误");
        }
        loginGuard.clear(nickname);
        // 历史 SHA-256 哈希在成功登录后无感升级为 BCrypt
        if (PasswordUtil.isLegacy(u.getPassword())) {
            u.setPassword(PasswordUtil.encode(req.getPassword()));
            userMapper.updateById(u);
        }
        return new AuthResp(tokenService.create(u.getId(), versionOf(u)), u);
    }

    /** 登出：递增 token_version，使已签发 access token 与 WS ticket 立即失效 */
    public void logout(Long uid) {
        int rows = userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, uid)
                .setSql("token_version = token_version + 1"));
        if (rows != 1) {
            throw new BizException(401, "用户不存在");
        }
    }

    /** 签发 WebSocket 短期 ticket（默认 60 秒） */
    public String createWsTicket(Long uid) {
        User u = userMapper.selectById(uid);
        if (u == null) {
            throw new BizException(401, "用户不存在");
        }
        return tokenService.createWsTicket(uid, versionOf(u));
    }

    public User me(Long uid) {
        User u = userMapper.selectById(uid);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        return u;
    }

    private int versionOf(User u) {
        return u.getTokenVersion() == null ? 0 : u.getTokenVersion();
    }

    private String writeTags(List<String> tags) {
        try {
            List<String> clean = new ArrayList<>();
            for (String t : tags == null ? List.<String>of() : tags) {
                if (t != null && !t.trim().isEmpty() && !clean.contains(t.trim())) {
                    clean.add(t.trim());
                }
            }
            return objectMapper.writeValueAsString(clean);
        } catch (Exception e) {
            return "[]";
        }
    }
}
