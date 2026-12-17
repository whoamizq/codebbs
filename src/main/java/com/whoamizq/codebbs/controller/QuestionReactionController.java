package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.dto.ResultDTO;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.QuestionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class QuestionReactionController {

    private final QuestionService questionService;

    public QuestionReactionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping("/api/questions/{id}/like")
    public ResultDTO<Map<String, Object>> toggleLike(@PathVariable("id") Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ResultDTO.errorOf(CustomizeErrorCode.NO_LOGIN);
        }
        return ResultDTO.okOf(questionService.toggleLike(id, user.getId()));
    }

    @PostMapping("/api/questions/{id}/bookmark")
    public ResultDTO<Map<String, Object>> toggleBookmark(@PathVariable("id") Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ResultDTO.errorOf(CustomizeErrorCode.NO_LOGIN);
        }
        return ResultDTO.okOf(questionService.toggleBookmark(id, user.getId()));
    }

    @PostMapping("/api/questions/{id}/delete")
    public ResultDTO<Void> deleteQuestion(@PathVariable("id") Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ResultDTO.errorOf(CustomizeErrorCode.NO_LOGIN);
        }
        questionService.deleteQuestion(id, user);
        return ResultDTO.okOf();
    }
}
