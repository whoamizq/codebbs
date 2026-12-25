package com.whoamizq.codebbs.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.whoamizq.codebbs.advice.GlobalViewAdvice;
import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.dto.CommentDTO;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.enums.CommentTypeEnum;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.model.QuestionReaction;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.CommentService;
import com.whoamizq.codebbs.service.MarkdownService;
import com.whoamizq.codebbs.service.QuestionService;
import com.whoamizq.codebbs.service.RedisService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Controller
public class QuestionController {

    private final QuestionService questionService;
    private final CommentService commentService;
    private final RedisService redisService;
    private final MarkdownService markdownService;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    public QuestionController(QuestionService questionService,
                              CommentService commentService,
                              RedisService redisService,
                              MarkdownService markdownService,
                              AppProperties appProperties,
                              ObjectMapper objectMapper) {
        this.questionService = questionService;
        this.commentService = commentService;
        this.redisService = redisService;
        this.markdownService = markdownService;
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/question/{id}")
    public String question(@PathVariable("id") String id,
                           Model model,
                           HttpSession session,
                           HttpServletRequest request) {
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
            commentDTO.setRenderedHtml(markdownService.renderToSafeHtml(commentDTO.getContent()));
        }

        boolean questionLiked = user != null && questionService.hasReacted(user.getId(), questionId, QuestionReaction.TYPE_LIKE);
        boolean questionBookmarked = user != null && questionService.hasReacted(user.getId(), questionId, QuestionReaction.TYPE_BOOKMARK);
        boolean canEdit = user != null && (Objects.equals(user.getId(), questionDTO.getCreator()) || user.isAdmin());

        String baseUrl = GlobalViewAdvice.resolveBaseUrl(appProperties, request);
        String canonicalUrl = baseUrl + "/question/" + questionDTO.getId();
        String questionHtml = markdownService.renderToSafeHtml(questionDTO.getDescription());

        model.addAttribute("question", questionDTO);
        model.addAttribute("questionHtml", questionHtml);
        model.addAttribute("canonicalUrl", canonicalUrl);
        model.addAttribute("seoDescription", questionDTO.getExcerpt());
        model.addAttribute("questionJsonLd", buildJsonLd(questionDTO, canonicalUrl));
        model.addAttribute("comments", comments);
        model.addAttribute("relatedQuestions", relatedQuestions);
        model.addAttribute("questionLiked", questionLiked);
        model.addAttribute("questionBookmarked", questionBookmarked);
        model.addAttribute("canEdit", canEdit);
        return "question";
    }

    private String buildJsonLd(QuestionDTO question, String canonicalUrl) {
        try {
            Map<String, Object> ld = new LinkedHashMap<>();
            ld.put("@context", "https://schema.org");
            ld.put("@type", "DiscussionForumPosting");
            ld.put("headline", StringUtils.defaultString(question.getTitle()));
            ld.put("text", question.getExcerpt());
            ld.put("url", canonicalUrl);
            if (question.getGmtCreate() != null) {
                ld.put("datePublished", Instant.ofEpochMilli(question.getGmtCreate()).toString());
            }
            if (question.getGmtModified() != null) {
                ld.put("dateModified", Instant.ofEpochMilli(question.getGmtModified()).toString());
            }
            if (question.getUser() != null && StringUtils.isNotBlank(question.getUser().getName())) {
                Map<String, Object> author = new LinkedHashMap<>();
                author.put("@type", "Person");
                author.put("name", question.getUser().getName());
                ld.put("author", author);
            }
            ld.put("interactionStatistic", List.of(
                    Map.of("@type", "InteractionCounter",
                            "interactionType", "https://schema.org/LikeAction",
                            "userInteractionCount", question.getLikeCount() != null ? question.getLikeCount() : 0),
                    Map.of("@type", "InteractionCounter",
                            "interactionType", "https://schema.org/CommentAction",
                            "userInteractionCount", question.getCommentCount() != null ? question.getCommentCount() : 0),
                    Map.of("@type", "InteractionCounter",
                            "interactionType", "https://schema.org/ViewAction",
                            "userInteractionCount", question.getViewCount() != null ? question.getViewCount() : 0)
            ));
            // Escape '</' to prevent any premature script-tag breakout
            return objectMapper.writeValueAsString(ld).replace("</", "<\\/");
        } catch (Exception e) {
            return "{}";
        }
    }
}
