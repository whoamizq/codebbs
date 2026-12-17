package com.whoamizq.codebbs.mapper;

import com.whoamizq.codebbs.model.QuestionReaction;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface QuestionReactionMapper {

    int countByUserAndQuestionAndType(@Param("userId") Long userId,
                                      @Param("questionId") Long questionId,
                                      @Param("type") int type);

    int insert(QuestionReaction reaction);

    int deleteByUserAndQuestionAndType(@Param("userId") Long userId,
                                       @Param("questionId") Long questionId,
                                       @Param("type") int type);

    int deleteByQuestionId(@Param("questionId") Long questionId);

    long countBookmarkedQuestions(@Param("userId") Long userId);

    List<Long> selectBookmarkedQuestionIds(@Param("userId") Long userId,
                                           @Param("offset") int offset,
                                           @Param("limit") int limit);
}
