package com.whoamizq.codebbs.interceptor;

import com.whoamizq.codebbs.config.AppProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final SessionInterceptor sessionInterceptor;
    private final LocaleChangeInterceptor localeChangeInterceptor;
    private final RateLimitInterceptor rateLimitInterceptor;
    private final AppProperties appProperties;

    public WebConfig(SessionInterceptor sessionInterceptor,
                     LocaleChangeInterceptor localeChangeInterceptor,
                     RateLimitInterceptor rateLimitInterceptor,
                     AppProperties appProperties) {
        this.sessionInterceptor = sessionInterceptor;
        this.localeChangeInterceptor = localeChangeInterceptor;
        this.rateLimitInterceptor = rateLimitInterceptor;
        this.appProperties = appProperties;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(localeChangeInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/css/**", "/js/**", "/images/**", "/uploads/**", "/files/**", "/webjars/**",
                        "/robots.txt", "/sitemap.xml", "/rss.xml", "/health");

        registry.addInterceptor(sessionInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/fonts/**",
                        "/uploads/**",
                        "/files/**",
                        "/webjars/**",
                        "/favicon.ico",
                        "/robots.txt",
                        "/sitemap.xml",
                        "/rss.xml",
                        "/health",
                        "/error"
                );

        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/fonts/**",
                        "/uploads/**",
                        "/files/**",
                        "/webjars/**",
                        "/favicon.ico",
                        "/robots.txt",
                        "/sitemap.xml",
                        "/rss.xml",
                        "/health",
                        "/error"
                );
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String urlPrefix = appProperties.getStorage().getLocal().getUrlPrefix();
        if (!urlPrefix.startsWith("/")) {
            urlPrefix = "/" + urlPrefix;
        }
        if (urlPrefix.endsWith("/")) {
            urlPrefix = urlPrefix.substring(0, urlPrefix.length() - 1);
        }
        Path uploadDir = Paths.get(appProperties.getStorage().getLocal().getDir()).toAbsolutePath().normalize();
        registry.addResourceHandler(urlPrefix + "/**")
                .addResourceLocations(uploadDir.toUri().toString());
    }
}
