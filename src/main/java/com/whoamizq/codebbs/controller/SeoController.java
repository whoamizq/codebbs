package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.advice.GlobalViewAdvice;
import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.enums.CategoryEnum;
import com.whoamizq.codebbs.service.QuestionService;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Technical SEO, syndication, and operational endpoints:
 * /robots.txt, /sitemap.xml, /rss.xml, and /health.
 */
@RestController
public class SeoController {

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter RFC_1123 = DateTimeFormatter.RFC_1123_DATE_TIME.withZone(ZoneOffset.UTC);

    private final QuestionService questionService;
    private final AppProperties appProperties;

    public SeoController(QuestionService questionService, AppProperties appProperties) {
        this.questionService = questionService;
        this.appProperties = appProperties;
    }

    @GetMapping(value = "/robots.txt", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> robots(HttpServletRequest request) {
        String baseUrl = GlobalViewAdvice.resolveBaseUrl(appProperties, request);
        String body = """
                User-agent: *
                Allow: /
                Disallow: /admin
                Disallow: /profile
                Disallow: /publish
                Disallow: /login
                Disallow: /register
                Disallow: /forgot-password
                Disallow: /reset-password
                Disallow: /api/

                Sitemap: %s/sitemap.xml
                """.formatted(baseUrl);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofHours(6)).cachePublic())
                .body(body);
    }

    @GetMapping(value = "/sitemap.xml", produces = "application/xml;charset=UTF-8")
    public ResponseEntity<String> sitemap(HttpServletRequest request) {
        String baseUrl = GlobalViewAdvice.resolveBaseUrl(appProperties, request);
        List<QuestionDTO> latest = questionService.listLatestForFeed(1000);
        String today = ISO_DATE.format(Instant.now());

        StringBuilder xml = new StringBuilder(4096);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");

        appendUrl(xml, baseUrl + "/", today, "daily", "1.0");
        for (CategoryEnum cat : CategoryEnum.all()) {
            appendUrl(xml, baseUrl + "/?category=" + cat.getCode(), today, "daily", "0.8");
        }
        for (QuestionDTO q : latest) {
            if (q.getId() == null) {
                continue;
            }
            long ts = q.getGmtModified() != null ? q.getGmtModified()
                    : (q.getGmtCreate() != null ? q.getGmtCreate() : System.currentTimeMillis());
            String lastMod = ISO_DATE.format(Instant.ofEpochMilli(ts));
            appendUrl(xml, baseUrl + "/question/" + q.getId(), lastMod, "weekly", "0.7");
        }
        xml.append("</urlset>\n");

        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(30)).cachePublic())
                .body(xml.toString());
    }

    @GetMapping(value = "/rss.xml", produces = "application/rss+xml;charset=UTF-8")
    public ResponseEntity<String> rss(HttpServletRequest request) {
        String baseUrl = GlobalViewAdvice.resolveBaseUrl(appProperties, request);
        List<QuestionDTO> latest = questionService.listLatestForFeed(20);
        String siteName = StringUtils.defaultIfBlank(appProperties.getSite().getName(), "CodeBBS");
        String siteDesc = StringUtils.defaultIfBlank(appProperties.getSite().getSubtitle(),
                "Open-source AI & Engineering Community");

        StringBuilder xml = new StringBuilder(4096);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<rss version=\"2.0\" xmlns:atom=\"http://www.w3.org/2005/Atom\">\n");
        xml.append("  <channel>\n");
        xml.append("    <title>").append(escapeXml(siteName)).append("</title>\n");
        xml.append("    <link>").append(escapeXml(baseUrl + "/")).append("</link>\n");
        xml.append("    <description>").append(escapeXml(siteDesc)).append("</description>\n");
        xml.append("    <atom:link href=\"").append(escapeXml(baseUrl + "/rss.xml"))
                .append("\" rel=\"self\" type=\"application/rss+xml\"/>\n");
        xml.append("    <lastBuildDate>").append(RFC_1123.format(Instant.now())).append("</lastBuildDate>\n");

        for (QuestionDTO q : latest) {
            if (q.getId() == null) {
                continue;
            }
            String link = baseUrl + "/question/" + q.getId();
            long created = q.getGmtCreate() != null ? q.getGmtCreate() : System.currentTimeMillis();
            xml.append("    <item>\n");
            xml.append("      <title>").append(escapeXml(StringUtils.defaultString(q.getTitle()))).append("</title>\n");
            xml.append("      <link>").append(escapeXml(link)).append("</link>\n");
            xml.append("      <guid isPermaLink=\"true\">").append(escapeXml(link)).append("</guid>\n");
            xml.append("      <pubDate>").append(RFC_1123.format(Instant.ofEpochMilli(created))).append("</pubDate>\n");
            xml.append("      <description>").append(escapeXml(q.getExcerpt())).append("</description>\n");
            xml.append("    </item>\n");
        }

        xml.append("  </channel>\n");
        xml.append("</rss>\n");

        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(15)).cachePublic())
                .body(xml.toString());
    }

    @GetMapping(value = "/health", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "app", StringUtils.defaultIfBlank(appProperties.getSite().getName(), "CodeBBS")
        );
    }

    private void appendUrl(StringBuilder xml, String loc, String lastMod, String changeFreq, String priority) {
        xml.append("  <url>\n");
        xml.append("    <loc>").append(escapeXml(loc)).append("</loc>\n");
        xml.append("    <lastmod>").append(lastMod).append("</lastmod>\n");
        xml.append("    <changefreq>").append(changeFreq).append("</changefreq>\n");
        xml.append("    <priority>").append(priority).append("</priority>\n");
        xml.append("  </url>\n");
    }

    private String escapeXml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
