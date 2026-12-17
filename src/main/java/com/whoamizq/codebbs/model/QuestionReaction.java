package com.whoamizq.codebbs.model;

import lombok.Data;

@Data
public class QuestionReaction {
    public static final int TYPE_LIKE = 1;
    public static final int TYPE_BOOKMARK = 2;

    private Long id;
    private Long userId;
    private Long questionId;
    private Integer type;
    private Long gmtCreate;
}
