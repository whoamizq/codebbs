package com.whoamizq.codebbs.exception;

public enum CustomizeErrorCode implements ICustomizeErrorCode {

    QUESTION_NOT_FOUND(2001, "err.question.not.found", "Post not found"),
    TARGET_PARAM_NOT_FOUND(2002, "err.target.not.found", "No target post or comment selected"),
    NO_LOGIN(2003, "err.no.login", "Please sign in first"),
    SYS_ERROR(2004, "err.sys.error", "Service is temporarily busy, please try again later"),
    TYPE_PARAM_WRONG(2005, "err.type.wrong", "Invalid comment type"),
    COMMENT_NOT_FOUND(2006, "err.comment.not.found", "Comment not found"),
    CONTENT_IS_EMPTY(2007, "err.content.empty", "Content cannot be empty"),
    READ_NOTIFICATION_FAIL(2008, "err.read.notification.fail", "You cannot access another user's notification"),
    NOTIFICATION_NOT_FOUND(2009, "err.notification.not.found", "Notification not found"),
    FILE_UPLOAD_FAIL(2010, "err.file.upload.fail", "Image upload failed"),
    INVALID_INPUT(2011, "err.invalid.input", "Invalid input"),
    INVALID_OPERATION(2012, "err.invalid.operation", "Operation not permitted"),
    TOO_MANY_REQUESTS(2029, "err.rate.limit", "Too many requests, please slow down and try again shortly");

    private final Integer code;
    private final String messageKey;
    private final String message;

    CustomizeErrorCode(Integer code, String messageKey, String message) {
        this.code = code;
        this.messageKey = messageKey;
        this.message = message;
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public Integer getCode() {
        return code;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
