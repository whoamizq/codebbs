package com.whoamizq.codebbs.dto;

import lombok.Data;

@Data
public class QuestionQueryDTO {
    private String search;
    private String sort;
    private Long time;
    private String tag;
    private String category;
    private Integer page;
    private Integer size;
}
