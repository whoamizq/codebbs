package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.annotation.RateLimit;
import com.whoamizq.codebbs.dto.CommentCreateDTO;
import com.whoamizq.codebbs.dto.CommentDTO;
import com.whoamizq.codebbs.dto.ResultDTO;
import com.whoamizq.codebbs.enums.CommentTypeEnum;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.model.Comment;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.CommentService;
import com.whoamizq.codebbs.utils.I18nUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
public class CommentController {

    private final CommentService commentService;
    private final I18nUtil i18nUtil;

    public CommentController(CommentService commentService, I18nUtil i18nUtil) {
        this.commentService = commentService;
        this.i18nUtil = i18nUtil;
    }

    @RateLimit(key = "comment", maxRequests = 20, windowSeconds = 60, perUser = true)
    @ResponseBody
    @PostMapping("/comment")
    public Object post(@RequestBody CommentCreateDTO commentCreateDTO,
                       HttpServletRequest request) {
        User user = (User) request.getSession().getAttribute("user");
        if (user == null) {
            return ResultDTO.errorOf(CustomizeErrorCode.NO_LOGIN.getCode(), i18nUtil.get(CustomizeErrorCode.NO_LOGIN));
        }
        if (commentCreateDTO == null || StringUtils.isBlank(commentCreateDTO.getContent())) {
            return ResultDTO.errorOf(CustomizeErrorCode.CONTENT_IS_EMPTY.getCode(), i18nUtil.get(CustomizeErrorCode.CONTENT_IS_EMPTY));
        }

        Comment comment = new Comment();
        comment.setParentId(commentCreateDTO.getParentId());
        comment.setContent(commentCreateDTO.getContent());
        comment.setType(commentCreateDTO.getType());
        comment.setGmtModified(System.currentTimeMillis());
        comment.setGmtCreate(System.currentTimeMillis());
        comment.setCommentator(user.getId());
        comment.setLikeCount(0L);
        commentService.insert(comment, user);
        return ResultDTO.okOf();
    }

    @ResponseBody
    @GetMapping("/comment/{id}")
    public ResultDTO<List<CommentDTO>> comments(@PathVariable(name = "id") Long id) {
        List<CommentDTO> commentDTOS = commentService.listByTargetId(id, CommentTypeEnum.COMMENT);
        return ResultDTO.okOf(commentDTOS);
    }

    @ResponseBody
    @PostMapping("/api/comments/{id}/delete")
    public ResultDTO<Void> deleteComment(@PathVariable("id") Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ResultDTO.errorOf(CustomizeErrorCode.NO_LOGIN.getCode(), i18nUtil.get(CustomizeErrorCode.NO_LOGIN));
        }
        commentService.deleteComment(id, user);
        return ResultDTO.okOf();
    }
}
