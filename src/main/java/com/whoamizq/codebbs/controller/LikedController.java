package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.dto.ResultDTO;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.mapper.CommentMapper;
import com.whoamizq.codebbs.model.Comment;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.RedisService;
import com.whoamizq.codebbs.utils.I18nUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class LikedController {

    private final RedisService redisService;
    private final CommentMapper commentMapper;
    private final I18nUtil i18nUtil;

    public LikedController(RedisService redisService, CommentMapper commentMapper, I18nUtil i18nUtil) {
        this.redisService = redisService;
        this.commentMapper = commentMapper;
        this.i18nUtil = i18nUtil;
    }

    @PostMapping("/api/comments/{commentId}/like")
    public ResultDTO<Map<String, Object>> toggleLike(@PathVariable("commentId") Long commentId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ResultDTO.errorOf(CustomizeErrorCode.NO_LOGIN.getCode(), i18nUtil.get(CustomizeErrorCode.NO_LOGIN));
        }
        Comment comment = commentMapper.selectByPrimaryKey(commentId);
        if (comment == null) {
            return ResultDTO.errorOf(CustomizeErrorCode.COMMENT_NOT_FOUND.getCode(), i18nUtil.get(CustomizeErrorCode.COMMENT_NOT_FOUND));
        }

        boolean liked = redisService.toggleLike(commentId, user.getId());
        long fallback = comment.getLikeCount() != null ? comment.getLikeCount() : 0L;
        long count = redisService.getLikedCount(commentId, fallback);
        return ResultDTO.okOf(Map.of("liked", liked, "count", count));
    }
}
