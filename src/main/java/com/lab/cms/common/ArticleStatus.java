package com.lab.cms.common;

/**
 * 文章状态机：0 草稿，1 待审核，2 已发布，3 已驳回，4 已下架。
 */
public enum ArticleStatus {
    DRAFT(0, "草稿"),
    PENDING(1, "待审核"),
    PUBLISHED(2, "已发布"),
    REJECTED(3, "已驳回"),
    OFFLINE(4, "已下架");

    private final int code;
    private final String label;

    ArticleStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public static String labelOf(Integer code) {
        if (code == null) {
            return "";
        }
        for (ArticleStatus status : values()) {
            if (status.code == code) {
                return status.label;
            }
        }
        return "未知";
    }
}
