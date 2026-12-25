package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.dto.UserProfileStatsDTO;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.QuestionService;
import com.whoamizq.codebbs.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Objects;

/**
 * Public member profile page displaying author bio, aggregate stats, and published posts.
 */
@Controller
public class UserController {

    private final UserService userService;
    private final QuestionService questionService;

    public UserController(UserService userService, QuestionService questionService) {
        this.userService = userService;
        this.questionService = questionService;
    }

    @GetMapping("/user/{id}")
    public String userProfile(@PathVariable("id") String id,
                              @RequestParam(name = "page", defaultValue = "1") Integer page,
                              @RequestParam(name = "size", defaultValue = "10") Integer size,
                              HttpSession session,
                              Model model) {
        Long userId;
        try {
            userId = Long.parseLong(id);
        } catch (NumberFormatException e) {
            throw new CustomizeException(CustomizeErrorCode.INVALID_INPUT);
        }

        User profileUser = userService.getFullUser(userId);
        if (profileUser == null) {
            throw new CustomizeException(CustomizeErrorCode.INVALID_INPUT);
        }

        User currentUser = (User) session.getAttribute("user");
        boolean isSelf = currentUser != null && Objects.equals(currentUser.getId(), profileUser.getId());

        UserProfileStatsDTO authorStats = questionService.getAuthorStats(userId);
        PaginationDTO<QuestionDTO> pagination = questionService.list(userId, page, size);

        model.addAttribute("profileUser", profileUser);
        model.addAttribute("authorStats", authorStats);
        model.addAttribute("pagination", pagination);
        model.addAttribute("isSelf", isSelf);
        return "user";
    }
}
