package com.lab.cms.vo;

import com.lab.cms.security.LoginUser;

import java.util.ArrayList;
import java.util.List;

public class LoginUserVO {
    private Long userId;
    private String username;
    private String nickname;
    private List<String> roles = new ArrayList<>();
    private List<String> permissions = new ArrayList<>();

    public static LoginUserVO from(LoginUser user) {
        LoginUserVO vo = new LoginUserVO();
        vo.setUserId(user.getUserId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setRoles(new ArrayList<>(user.getRoles()));
        vo.setPermissions(new ArrayList<>(user.getPermissions()));
        return vo;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) { this.roles = roles; }
    public List<String> getPermissions() { return permissions; }
    public void setPermissions(List<String> permissions) { this.permissions = permissions; }
}
