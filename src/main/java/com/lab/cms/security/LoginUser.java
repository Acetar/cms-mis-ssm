package com.lab.cms.security;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

/**
 * 登录用户会话对象：用户信息 + 角色编码 + 权限编码。
 */
public class LoginUser implements Serializable {
    public static final String SESSION_KEY = "LOGIN_USER";
    public static final String USER_ID_KEY = "LOGIN_USER_ID";

    private Long userId;
    private String username;
    private String nickname;
    private Set<String> roles = new HashSet<>();
    private Set<String> permissions = new HashSet<>();

    public boolean hasPermission(String code) {
        return permissions.contains("*:*:*") || permissions.contains(code);
    }

    public boolean hasRole(String roleCode) {
        return roles.contains(roleCode);
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public Set<String> getRoles() { return roles; }
    public void setRoles(Set<String> roles) { this.roles = roles; }
    public Set<String> getPermissions() { return permissions; }
    public void setPermissions(Set<String> permissions) { this.permissions = permissions; }
}
