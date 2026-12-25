package com.whoamizq.codebbs.mapper;

import com.whoamizq.codebbs.dto.ContributorDTO;
import com.whoamizq.codebbs.dto.QuestionQueryDTO;
import com.whoamizq.codebbs.dto.UserProfileStatsDTO;
import com.whoamizq.codebbs.model.Question;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface QuestionExtMapper {
    int incView(Question record);

    int incCommentCount(Question record);

    int decCommentCount(@Param("id") Long id);

    int updateLikeCountDelta(@Param("id") Long id, @Param("delta") int delta);

    int insertFull(Question question);

    int updateContent(Question question);

    int updateModeration(@Param("id") Long id, @Param("pinned") Boolean pinned, @Param("featured") Boolean featured);

    int deleteById(@Param("id") Long id);

    Question selectFullById(@Param("id") Long id);

    List<Question> selectByIds(@Param("ids") List<Long> ids);

    List<Question> selectByCreator(@Param("creator") Long creator, @Param("offset") int offset, @Param("limit") int limit);

    List<Question> selectRelated(Question question);

    List<Question> selectTopHot(@Param("limit") int limit);

    List<Question> selectLatestForFeed(@Param("limit") int limit);

    Integer countBySearch(QuestionQueryDTO questionQueryDTO);

    List<Question> selectBySearch(QuestionQueryDTO questionQueryDTO);

    long countAllQuestions();

    long countTodayQuestions(@Param("since") long since);

    long countAllComments();

    List<ContributorDTO> selectTopContributors(@Param("limit") int limit);

    UserProfileStatsDTO selectAuthorStats(@Param("creator") Long creator);
}
