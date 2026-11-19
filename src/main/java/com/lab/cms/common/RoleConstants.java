package com.lab.cms.common;

/**
 * 角色编码常量，避免业务代码散落魔法字符串。
 */
public final class RoleConstants {
    public static final String SUPER_ADMIN = "SUPER_ADMIN";
    public static final String EDITOR = "EDITOR";
    public static final String AUDITOR = "AUDITOR";
    public static final String AUTHOR = "AUTHOR";

    private RoleConstants() {
    }
}
