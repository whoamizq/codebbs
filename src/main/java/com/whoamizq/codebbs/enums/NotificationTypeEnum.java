package com.whoamizq.codebbs.enums;

public enum NotificationTypeEnum {
    REPLY_QUESTION(1, "notify.reply.question", "replied to post"),
    REPLY_COMMENT(2, "notify.reply.comment", "replied to comment");

    private final int type;
    private final String messageKey;
    private final String name;

    NotificationTypeEnum(int type, String messageKey, String name) {
        this.type = type;
        this.messageKey = messageKey;
        this.name = name;
    }

    public int getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public static String nameOfType(int type) {
        for (NotificationTypeEnum typeEnum : values()) {
            if (typeEnum.getType() == type) {
                return typeEnum.getName();
            }
        }
        return "";
    }

    public static String messageKeyOfType(int type) {
        for (NotificationTypeEnum typeEnum : values()) {
            if (typeEnum.getType() == type) {
                return typeEnum.getMessageKey();
            }
        }
        return "notify.reply.question";
    }
}
