package com.whoamizq.codebbs.advice;

import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.enums.CategoryEnum;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.Locale;

/**
 * Exposes safe site configuration, categories, and active language to all Thymeleaf views.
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
