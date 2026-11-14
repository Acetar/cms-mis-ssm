package com.lab.cms.security;

import javax.servlet.http.HttpSession;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 轻量会话注册表：用于权限/角色/状态变更后使目标用户会话失效。
 */
public final class SessionRegistry {
    private static final Map<Long, Set<HttpSession>> SESSIONS = new ConcurrentHashMap<>();

    private SessionRegistry() {
    }

    public static void register(Long userId, HttpSession session) {
        if (userId == null || session == null) {
            return;
        }
        SESSIONS.computeIfAbsent(userId, key -> ConcurrentHashMap.newKeySet()).add(session);
    }

    public static void remove(HttpSession session) {
        if (session == null) {
            return;
        }
        for (Set<HttpSession> sessions : SESSIONS.values()) {
            sessions.remove(session);
        }
    }

    public static void invalidate(Long userId) {
        if (userId == null) {
            return;
        }
        Set<HttpSession> sessions = SESSIONS.remove(userId);
        if (sessions == null) {
            return;
        }
        for (HttpSession session : sessions) {
            try {
                session.invalidate();
            } catch (IllegalStateException ignored) {
                // 会话已失效，忽略。
            }
        }
    }

    public static Set<HttpSession> snapshot(Long userId) {
        Set<HttpSession> sessions = SESSIONS.get(userId);
        return sessions == null ? Collections.emptySet() : sessions;
    }
}
