package com.whoamizq.codebbs.service;

import org.apache.commons.lang3.StringUtils;
import org.commonmark.Extension;
import org.commonmark.ext.autolink.AutolinkExtension;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Server-side Markdown-to-HTML renderer with GFM extensions and strict Jsoup XSS sanitization.
 * Ensures search engines and readers receive complete HTML immediately without client-side FOUC.
 */
@Service
public class MarkdownService {

    private static final String DUMMY_BASE_URI = "https://codebbs.local";

    private final Parser parser;
    private final HtmlRenderer renderer;
    private final Safelist safelist;

    public MarkdownService() {
        List<Extension> extensions = List.of(
                TablesExtension.create(),
                StrikethroughExtension.create(),
                AutolinkExtension.create()
        );
        this.parser = Parser.builder()
                .extensions(extensions)
                .build();
        this.renderer = HtmlRenderer.builder()
                .extensions(extensions)
                .softbreak("<br />\n")
                .escapeHtml(true)
                .sanitizeUrls(true)
                .build();
        this.safelist = Safelist.relaxed()
                .addTags("del", "s", "hr")
                .addAttributes("code", "class")
                .addAttributes("pre", "class")
                .addAttributes("th", "align")
                .addAttributes("td", "align")
                .addAttributes("a", "target", "rel")
                .addAttributes("img", "loading")
                .preserveRelativeLinks(true);
    }

    public String renderToSafeHtml(String markdown) {
        if (StringUtils.isBlank(markdown)) {
            return "";
        }
        Node document = parser.parse(markdown);
        String rawHtml = renderer.render(document);
        Document.OutputSettings outputSettings = new Document.OutputSettings().prettyPrint(false);
        String cleaned = Jsoup.clean(rawHtml, DUMMY_BASE_URI, safelist, outputSettings);

        Document fragment = Jsoup.parseBodyFragment(cleaned);
        fragment.outputSettings(outputSettings);

        for (Element link : fragment.select("a[href]")) {
            String href = link.attr("href").trim();
            if (href.startsWith("http://") || href.startsWith("https://")) {
                link.attr("target", "_blank");
                link.attr("rel", "nofollow noopener noreferrer");
            }
        }
        for (Element img : fragment.select("img")) {
            img.attr("loading", "lazy");
        }
        return fragment.body().html();
    }
}
