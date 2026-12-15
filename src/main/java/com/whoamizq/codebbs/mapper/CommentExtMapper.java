package com.whoamizq.codebbs.mapper;

import com.whoamizq.codebbs.model.Comment;
import org.apache.ibatis.annotations.Param;

public interface CommentExtMapper {
    int incCommentCount(Comment comment);

    int updateLikeCount(@Param("id") Long id, @Param("likeCount") Long likeCount);
}
