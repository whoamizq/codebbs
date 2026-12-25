package com.whoamizq.codebbs.advice;

import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.enums.CategoryEnum;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.Locale;

/**
 * Exposes safe site configuration, categories, base URL, and active language to all Thymeleaf views.
 */
@ControllerAdvice
public class GlobalViewAdvice {

    private final AppProperties appProperties;

    public GlobalViewAdvice(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @ModelAttribute("siteConfig")
    public AppProperties.Site siteConfig() {
        return appProperties.getSite();
    }

    @ModelAttribute("siteBaseUrl")
    public String siteBaseUrl(HttpServletRequest request) {
        return resolveBaseUrl(appProperties, request);
    }

    public static String resolveBaseUrl(AppProperties appProperties, HttpServletRequest request) {
        String configured = appProperties.getSite().getNormalizedBaseUrl();
        if (request == null) {
            return configured;
        }
        boolean configuredIsLocal = configured.contains("localhost") || configured.contains("127.0.0.1");
        String host = request.getServerName();
        boolean requestIsLocal = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host);
        if (!configuredIsLocal || requestIsLocal) {
            return configured;
        }
        String forwardedProto = request.getHeader("X-Forwarded-Proto");
        String scheme = StringUtils.isNotBlank(forwardedProto) ? forwardedProto.split(",")[0].trim() : request.getScheme();
        int port = request.getServerPort();
        boolean defaultPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return defaultPort ? scheme + "://" + host : scheme + "://" + host + ":" + port;
    }

    @ModelAttribute("githubLoginEnabled")
    public boolean githubLoginEnabled() {
        return appProperties.getGithub().isEnabled();
    }

    @ModelAttribute("aiEnabled")
    public boolean aiEnabled() {
        return appProperties.getAi().isReady();
    }

    @ModelAttribute("allCategories")
    public List<CategoryEnum> allCategories() {
        return CategoryEnum.all();
    }

    @ModelAttribute("currentLang")
    public String currentLang() {
        Locale locale = LocaleContextHolder.getLocale();
        return "zh".equalsIgnoreCase(locale.getLanguage()) ? "zh" : "en";
    }
}
