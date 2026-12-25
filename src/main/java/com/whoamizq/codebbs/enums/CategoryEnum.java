package com.whoamizq.codebbs.enums;

import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.List;

public enum CategoryEnum {
    AI("ai", "AI 实践", "cat.ai", "bi-stars", "cat-ai"),
    PROMPT("prompt", "Prompt 分享", "cat.prompt", "bi-chat-square-quote", "cat-prompt"),
    QA("qa", "技术问答", "cat.qa", "bi-question-circle", "cat-qa"),
    DEBUG("debug", "踩坑排错", "cat.debug", "bi-bug", "cat-debug"),
    RESOURCE("resource", "工具资源", "cat.resource", "bi-box-seam", "cat-resource"),
    SHARE("share", "综合分享", "cat.share", "bi-journal-text", "cat-share");

    private final String code;
    private final String label;
    private final String messageKey;
    private final String icon;
    private final String cssClass;

    CategoryEnum(String code, String label, String messageKey, String icon, String cssClass) {
        this.code = code;
        this.label = label;
        this.messageKey = messageKey;
        this.icon = icon;
        this.cssClass = cssClass;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public String getIcon() {
        return icon;
    }

    public String getCssClass() {
        return cssClass;
    }

    public static CategoryEnum of(String code) {
        if (StringUtils.isBlank(code)) {
            return AI;
        }
        for (CategoryEnum c : values()) {
            if (c.code.equalsIgnoreCase(code.trim())) {
                return c;
            }
        }
        return SHARE;
    }

    public static boolean isValid(String code) {
        if (StringUtils.isBlank(code)) {
            return false;
        }
        return Arrays.stream(values()).anyMatch(c -> c.code.equalsIgnoreCase(code.trim()));
    }

    public static List<CategoryEnum> all() {
        return Arrays.asList(values());
    }
}
