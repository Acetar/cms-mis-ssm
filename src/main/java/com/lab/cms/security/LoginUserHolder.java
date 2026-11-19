package com.lab.cms.security;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpSession;

/**
 * 从当前请求的 Session 中读取登录用户。
 */
public final class LoginUserHolder {
    private LoginUserHolder() {
    }

    public static LoginUser get() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes)) {
            return null;
        }
        HttpSession session = ((ServletRequestAttributes) attributes).getRequest().getSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(LoginUser.SESSION_KEY);
        return value instanceof LoginUser ? (LoginUser) value : null;
    }

    public static Long getUserId() {
        LoginUser user = get();
        return user == null ? null : user.getUserId();
    }

    public static String getUsername() {
        LoginUser user = get();
        return user == null ? null : user.getUsername();
    }
}
