package com.whoamizq.codebbs.utils;

import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

@Component
public class I18nUtil {

    private final MessageSource messageSource;

    public I18nUtil(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public String get(String key, Object... args) {
        return messageSource.getMessage(key, args, key, LocaleContextHolder.getLocale());
    }

    public String get(CustomizeErrorCode errorCode) {
        if (errorCode == null) {
            return get(CustomizeErrorCode.SYS_ERROR.getMessageKey());
        }
        return messageSource.getMessage(
                errorCode.getMessageKey(), null, errorCode.getMessage(), LocaleContextHolder.getLocale());
    }

    public String get(CustomizeException exception) {
        if (exception == null) {
            return get(CustomizeErrorCode.SYS_ERROR);
        }
        if (StringUtils.isNotBlank(exception.getMessageKey())) {
            return messageSource.getMessage(
                    exception.getMessageKey(), null, exception.getMessage(), LocaleContextHolder.getLocale());
        }
        return exception.getMessage();
    }
}
