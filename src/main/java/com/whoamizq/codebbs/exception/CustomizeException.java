package com.whoamizq.codebbs.exception;

public class CustomizeException extends RuntimeException {
    private final String message;
    private final Integer code;
    private final String messageKey;

    public CustomizeException(ICustomizeErrorCode errorCode) {
        this.code = errorCode.getCode();
        this.message = errorCode.getMessage();
        this.messageKey = (errorCode instanceof CustomizeErrorCode cec) ? cec.getMessageKey() : null;
    }

    @Override
    public String getMessage() {
        return message;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
