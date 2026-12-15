package com.whoamizq.codebbs.mapper;

import com.whoamizq.codebbs.dto.QuestionQueryDTO;
import com.whoamizq.codebbs.model.Question;

import java.util.List;

public interface QuestionExtMapper {
    int incView(Question record);

    int incCommentCount(Question record);

    List<Question> selectRelated(Question question);

    Integer countBySearch(QuestionQueryDTO questionQueryDTO);

    List<Question> selectBySearch(QuestionQueryDTO questionQueryDTO);

}
