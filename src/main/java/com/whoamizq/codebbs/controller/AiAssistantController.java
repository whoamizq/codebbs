package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.annotation.RateLimit;
import com.whoamizq.codebbs.dto.ResultDTO;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.AiAssistantService;
import com.whoamizq.codebbs.utils.I18nUtil;
import jakarta.servlet.http.HttpSession;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Endpoints for optional OpenAI-compatible AI features (post TL;DR & smart tag suggestions).
 */
@RestController
public class AiAssistantController {

    private final AiAssistantService aiAssistantService;
    private final I18nUtil i18nUtil;

    public AiAssistantController(AiAssistantService aiAssistantService, I18nUtil i18nUtil) {
        this.aiAssistantService = aiAssistantService;
        this.i18nUtil = i18nUtil;
    }

    @RateLimit(key = "ai_summary", maxRequests = 10, windowSeconds = 60)
    @PostMapping("/api/ai/summarize/{id}")
    public ResultDTO<Map<String, Object>> summarize(@PathVariable("id") Long id,
                                                    @RequestParam(value = "lang", required = false) String lang) {
        if (!aiAssistantService.isEnabled()) {
            return ResultDTO.errorOf(CustomizeErrorCode.INVALID_OPERATION.getCode(), i18nUtil.get("msg.ai.disabled"));
        }
        String effectiveLang = StringUtils.isNotBlank(lang)
                ? lang
                : LocaleContextHolder.getLocale().getLanguage();
        return ResultDTO.okOf(aiAssistantService.summarizeQuestion(id, effectiveLang));
    }

    @RateLimit(key = "ai_tags", maxRequests = 10, windowSeconds = 60, perUser = true)
    @PostMapping("/api/ai/suggest-tags")
    public ResultDTO<Map<String, Object>> suggestTags(@RequestBody Map<String, String> body, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ResultDTO.errorOf(CustomizeErrorCode.NO_LOGIN.getCode(), i18nUtil.get(CustomizeErrorCode.NO_LOGIN));
        }
        if (!aiAssistantService.isEnabled()) {
            return ResultDTO.errorOf(CustomizeErrorCode.INVALID_OPERATION.getCode(), i18nUtil.get("msg.ai.disabled"));
        }
        String title = body != null ? body.get("title") : null;
        String content = body != null ? body.get("content") : null;
        if (StringUtils.isAllBlank(title, content)) {
            return ResultDTO.errorOf(CustomizeErrorCode.CONTENT_IS_EMPTY.getCode(), i18nUtil.get("msg.ai.draft.empty"));
        }
        List<String> tags = aiAssistantService.suggestTags(title, content);
        return ResultDTO.okOf(Map.of("tags", tags));
    }
}
