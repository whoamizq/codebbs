package com.whoamizq.codebbs.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Optional OpenAI-compatible AI assistant supporting DeepSeek, OpenAI, OpenRouter, and local Ollama.
 * Provides cached article summaries (TL;DR) and smart tag suggestions constrained to the live tag catalog.
 */
@Service
@Slf4j
public class AiAssistantService {

    private static final String SUMMARY_CACHE_PREFIX = "cb:ai:summary:";
    private static final int MAX_CONTENT_CHARS = 6000;

    private final AppProperties appProperties;
    private final QuestionService questionService;
    private final TagService tagService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public AiAssistantService(AppProperties appProperties,
                              QuestionService questionService,
                              TagService tagService,
                              StringRedisTemplate redisTemplate,
                              ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.questionService = questionService;
        this.tagService = tagService;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public boolean isEnabled() {
        return appProperties.getAi().isReady();
    }

    public Map<String, Object> summarizeQuestion(Long questionId, String lang) {
        requireEnabled();
        String safeLang = "zh".equalsIgnoreCase(lang) ? "zh" : "en";
        String cacheKey = SUMMARY_CACHE_PREFIX + questionId + ":" + safeLang;
        String model = appProperties.getAi().getModel();

        String cachedSummary = readCacheSafe(cacheKey);
        if (StringUtils.isNotBlank(cachedSummary)) {
            return Map.of("summary", cachedSummary, "model", model, "cached", true);
        }

        QuestionDTO question = questionService.getById(questionId);
        String body = truncate(question.getDescription(), MAX_CONTENT_CHARS);

        String systemPrompt = "zh".equals(safeLang)
                ? "你是一位资深技术编辑。请用简洁中文为这篇技术社区文章生成 TL;DR 摘要：输出 3 到 5 条核心要点（使用 Markdown 无序列表），保留关键技术名词与结论，不要输出开场白或多余客套。"
                : "You are a concise senior technical editor. Summarize this engineering community post into 3-5 crisp Markdown bullet takeaways (TL;DR). Keep exact tool/model names and conclusions. Output bullets only with no preamble.";

        String userPrompt = "Title: " + question.getTitle() + "\n\nContent:\n" + body;
        String summary = callChatCompletion(systemPrompt, userPrompt, 0.3, 450);

        writeCacheSafe(cacheKey, summary, Duration.ofHours(24));
        return Map.of("summary", summary, "model", model, "cached", false);
    }

    public List<String> suggestTags(String title, String content) {
        requireEnabled();
        if (StringUtils.isAllBlank(title, content)) {
            throw new CustomizeException(CustomizeErrorCode.CONTENT_IS_EMPTY);
        }

        List<String> allowedTags = tagService.getAllTagNames();
        if (allowedTags.isEmpty()) {
            return List.of();
        }

        String systemPrompt = "You classify technical & AI community posts. "
                + "Pick 3 to 5 most relevant tags STRICTLY from the allowed list below. "
                + "Reply ONLY with the selected tags separated by commas, no explanations or markdown.\n"
                + "Allowed tags: " + String.join(", ", allowedTags);

        String userPrompt = "Title: " + StringUtils.defaultString(title)
                + "\n\nDraft:\n" + truncate(content, 2500);

        String raw = callChatCompletion(systemPrompt, userPrompt, 0.1, 100);
        return filterSuggestedTags(raw, allowedTags);
    }

    public List<String> filterSuggestedTags(String rawResponse, List<String> allowedTags) {
        if (StringUtils.isBlank(rawResponse) || allowedTags == null || allowedTags.isEmpty()) {
            return List.of();
        }
        Map<String, String> canonicalByLower = allowedTags.stream()
                .collect(Collectors.toMap(t -> t.toLowerCase(Locale.ROOT), t -> t, (a, b) -> a));

        Set<String> matched = new LinkedHashSet<>();
        String normalized = rawResponse.replace("，", ",").replace("\n", ",").replace("#", "");
        for (String token : normalized.split(",")) {
            String candidate = token.trim().replaceAll("^[-*\\d.\\s]+", "").trim();
            String canonical = canonicalByLower.get(candidate.toLowerCase(Locale.ROOT));
            if (canonical != null) {
                matched.add(canonical);
                if (matched.size() >= 5) {
                    break;
                }
            }
        }
        return new ArrayList<>(matched);
    }

    protected String callChatCompletion(String systemPrompt, String userPrompt, double temperature, int maxTokens) {
        AppProperties.Ai ai = appProperties.getAi();
        String endpoint = ai.getBaseUrl().replaceAll("/+$", "") + "/chat/completions";

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        int timeoutMs = Math.max(5, ai.getTimeoutSeconds()) * 1000;
        requestFactory.setConnectTimeout(Math.min(timeoutMs, 10_000));
        requestFactory.setReadTimeout(timeoutMs);

        RestClient.Builder builder = RestClient.builder().requestFactory(requestFactory);
        if (StringUtils.isNotBlank(ai.getApiKey())) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + ai.getApiKey().trim());
        }
        RestClient client = builder.build();

        Map<String, Object> payload = Map.of(
                "model", ai.getModel(),
                "temperature", temperature,
                "max_tokens", maxTokens,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        try {
            String responseBody = client.post()
                    .uri(endpoint)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);
            String text = root.path("choices").path(0).path("message").path("content").asText("");
            if (StringUtils.isBlank(text)) {
                throw new CustomizeException(CustomizeErrorCode.SYS_ERROR);
            }
            return text.trim();
        } catch (CustomizeException e) {
            throw e;
        } catch (Exception e) {
            log.error("AI assistant request failed (endpoint={}, model={}): {}", endpoint, ai.getModel(), e.getMessage());
            throw new CustomizeException(CustomizeErrorCode.SYS_ERROR);
        }
    }

    private void requireEnabled() {
        if (!isEnabled()) {
            throw new CustomizeException(CustomizeErrorCode.INVALID_OPERATION);
        }
    }

    private String readCacheSafe(String key) {
        try {
            return redisTemplate != null ? redisTemplate.opsForValue().get(key) : null;
        } catch (Exception e) {
            log.warn("Redis read failed for AI cache key {}: {}", key, e.getMessage());
            return null;
        }
    }

    private void writeCacheSafe(String key, String value, Duration ttl) {
        try {
            if (redisTemplate != null && StringUtils.isNotBlank(value)) {
                redisTemplate.opsForValue().set(key, value, ttl);
            }
        } catch (Exception e) {
            log.warn("Redis write failed for AI cache key {}: {}", key, e.getMessage());
        }
    }

    private String truncate(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxChars ? text : text.substring(0, maxChars) + "\n...[truncated]";
    }
}
