package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.dto.CommentDTO;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.enums.CommentTypeEnum;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.model.QuestionReaction;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.CommentService;
import com.whoamizq.codebbs.service.QuestionService;
import com.whoamizq.codebbs.service.RedisService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Objects;

@Controller
public class QuestionController {

    private final QuestionService questionService;
    private final CommentService commentService;
    private final RedisService redisService;

    public QuestionController(QuestionService questionService, CommentService commentService, RedisService redisService) {
        this.questionService = questionService;
        this.commentService = commentService;
        this.redisService = redisService;
    }

    @GetMapping("/question/{id}")
    public String question(@PathVariable("id") String id, Model model, HttpSession session) {
        Long questionId;
        try {
            questionId = Long.parseLong(id);
        } catch (NumberFormatException e) {
            throw new CustomizeException(CustomizeErrorCode.INVALID_INPUT);
        }

        QuestionDTO questionDTO = questionService.getById(questionId);
        List<QuestionDTO> relatedQuestions = questionService.selectRelated(questionDTO);
        List<CommentDTO> comments = commentService.listByTargetId(questionId, CommentTypeEnum.QUESTION);
        questionService.incview(questionId);

        User user = (User) session.getAttribute("user");
        for (CommentDTO commentDTO : comments) {
            long dbFallback = commentDTO.getLikeCount() != null ? commentDTO.getLikeCount() : 0L;
            long likedCount = redisService.getLikedCount(commentDTO.getId(), dbFallback);
            commentDTO.setLikedCount((int) likedCount);
            if (user != null && user.getId() != null) {
                commentDTO.setStatus(redisService.isLiked(commentDTO.getId(), user.getId()) ? 1 : 0);
            } else {
                commentDTO.setStatus(0);
            }
        }

        boolean questionLiked = user != null && questionService.hasReacted(user.getId(), questionId, QuestionReaction.TYPE_LIKE);
        boolean questionBookmarked = user != null && questionService.hasReacted(user.getId(), questionId, QuestionReaction.TYPE_BOOKMARK);
        boolean canEdit = user != null && (Objects.equals(user.getId(), questionDTO.getCreator()) || user.isAdmin());

        model.addAttribute("question", questionDTO);
        model.addAttribute("comments", comments);
        model.addAttribute("relatedQuestions", relatedQuestions);
        model.addAttribute("questionLiked", questionLiked);
        model.addAttribute("questionBookmarked", questionBookmarked);
        model.addAttribute("canEdit", canEdit);
        return "question";
    }
}
