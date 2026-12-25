package com.whoamizq.codebbs.mapper;

import com.whoamizq.codebbs.model.Comment;
import org.apache.ibatis.annotations.Param;

public interface CommentExtMapper {
    int incCommentCount(Comment comment);

    int decCommentCount(@Param("id") Long id);

    int updateLikeCount(@Param("id") Long id, @Param("likeCount") Long likeCount);

    int deleteSubCommentsByParentId(@Param("parentId") Long parentId);

    int deleteSubCommentsByQuestionId(@Param("questionId") Long questionId);

    int deleteTopCommentsByQuestionId(@Param("questionId") Long questionId);
}
