package com.whoamizq.codebbs.advice;

import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.enums.CategoryEnum;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/**
 * Exposes safe site configuration and category definitions to all Thymeleaf views.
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

    @ModelAttribute("wechatConfig")
    public AppProperties.Wechat wechatConfig() {
        return appProperties.getWechat();
    }

    @ModelAttribute("githubLoginEnabled")
    public boolean githubLoginEnabled() {
        return appProperties.getGithub().isEnabled();
    }

    @ModelAttribute("allCategories")
    public List<CategoryEnum> allCategories() {
        return CategoryEnum.all();
    }
}
