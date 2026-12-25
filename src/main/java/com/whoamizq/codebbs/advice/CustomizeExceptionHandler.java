package com.whoamizq.codebbs.advice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.whoamizq.codebbs.dto.ResultDTO;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.utils.I18nUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Objects;

/**
 * Global exception handler returning localized JSON for API requests and localized error pages for HTML requests.
 */
@ControllerAdvice
@Slf4j
public class CustomizeExceptionHandler {

    private final ObjectMapper objectMapper;
    private final I18nUtil i18nUtil;

    public CustomizeExceptionHandler(ObjectMapper objectMapper, I18nUtil i18nUtil) {
        this.objectMapper = objectMapper;
        this.i18nUtil = i18nUtil;
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handle(Throwable e, Model model,
                               HttpServletRequest request,
                               HttpServletResponse response) {
        if (isJsonRequest(request)) {
            ResultDTO<?> resultDTO;
            if (e instanceof CustomizeException customizeException) {
                resultDTO = ResultDTO.errorOf(customizeException.getCode(), i18nUtil.get(customizeException));
            } else {
                log.error("Unhandled JSON request error", e);
                resultDTO = ResultDTO.errorOf(
                        CustomizeErrorCode.SYS_ERROR.getCode(),
                        i18nUtil.get(CustomizeErrorCode.SYS_ERROR));
            }
            try {
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setStatus(HttpServletResponse.SC_OK);
                response.setCharacterEncoding("UTF-8");
                PrintWriter writer = response.getWriter();
                writer.write(objectMapper.writeValueAsString(resultDTO));
                writer.flush();
            } catch (IOException ioe) {
                log.warn("Failed to write JSON error response", ioe);
            }
            return null;
        }

        if (e instanceof CustomizeException customizeException) {
            if (Objects.equals(customizeException.getCode(), CustomizeErrorCode.TOO_MANY_REQUESTS.getCode())) {
                response.setStatus(429);
            }
            model.addAttribute("message", i18nUtil.get(customizeException));
        } else {
            log.error("Unhandled HTML request error", e);
            model.addAttribute("message", i18nUtil.get(CustomizeErrorCode.SYS_ERROR));
        }
        return new ModelAndView("error");
    }

    private boolean isJsonRequest(HttpServletRequest request) {
        String contentType = request.getContentType();
        String accept = request.getHeader("Accept");
        String uri = request.getRequestURI();
        return (contentType != null && contentType.contains(MediaType.APPLICATION_JSON_VALUE))
                || (accept != null && accept.contains(MediaType.APPLICATION_JSON_VALUE) && !accept.contains(MediaType.TEXT_HTML_VALUE))
                || (uri != null && (uri.startsWith("/api/") || uri.startsWith("/comment") || uri.startsWith("/file/")));
    }
}
