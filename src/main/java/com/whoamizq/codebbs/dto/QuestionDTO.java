package com.whoamizq.codebbs.dto;

import com.whoamizq.codebbs.enums.CategoryEnum;
import com.whoamizq.codebbs.model.User;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.i18n.LocaleContextHolder;

import java.util.Locale;

@Data
public class QuestionDTO {
    private Long id;
    private String title;
    private String description;
    private String tag;
    private String category;
    private Boolean pinned;
    private Boolean featured;
    private Long gmtCreate;
    private Long gmtModified;
    private Long creator;
    private Integer viewCount;
    private Integer commentCount;
    private Integer likeCount;
    private User user;

    public CategoryEnum getCategoryEnum() {
        return CategoryEnum.of(category);
    }

    public boolean isPinnedPost() {
        return Boolean.TRUE.equals(pinned);
    }

    public boolean isFeaturedPost() {
        return Boolean.TRUE.equals(featured);
    }

    /**
     * Plain-text excerpt stripped of Markdown syntax for rich feed cards.
     */
    public String getExcerpt() {
        if (StringUtils.isBlank(description)) {
            return "";
        }
        Locale locale = LocaleContextHolder.getLocale();
        boolean zh = locale != null && "zh".equalsIgnoreCase(locale.getLanguage());
        String codePlaceholder = zh ? " [代码片段] " : " [code] ";
        String imagePlaceholder = zh ? " [图片] " : " [image] ";
        String plain = description
                .replaceAll("```[\\s\\S]*?```", codePlaceholder)
                .replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", imagePlaceholder)
                .replaceAll("\\[([^\\]]+)\\]\\([^)]*\\)", "$1")
                .replaceAll("[#>*`_~\\-]{1,}", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (plain.length() <= 130) {
            return plain;
        }
        return plain.substring(0, 130) + "…";
    }

    public int getReadingMinutes() {
        if (StringUtils.isBlank(description)) {
            return 1;
        }
        return Math.max(1, (int) Math.ceil(description.length() / 400.0));
    }
}
