package com.whoamizq.codebbs.dto;

import com.whoamizq.codebbs.enums.CategoryEnum;
import com.whoamizq.codebbs.model.User;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;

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
        String plain = description
                .replaceAll("```[\\s\\S]*?```", " [代码片段] ")
                .replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", " [图片] ")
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
