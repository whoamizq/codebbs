package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.cache.HotTagCache;
import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.service.QuestionService;
import com.whoamizq.codebbs.service.TagService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class IndexController {

    private final QuestionService questionService;
    private final HotTagCache hotTagCache;
    private final TagService tagService;

    public IndexController(QuestionService questionService, HotTagCache hotTagCache, TagService tagService) {
        this.questionService = questionService;
        this.hotTagCache = hotTagCache;
        this.tagService = tagService;
    }

    @GetMapping("/")
    public String index(Model model,
                        @RequestParam(name = "page", defaultValue = "1") Integer page,
                        @RequestParam(name = "size", defaultValue = "10") Integer size,
                        @RequestParam(name = "search", required = false) String search,
                        @RequestParam(name = "tag", required = false) String tag,
                        @RequestParam(name = "category", required = false) String category,
                        @RequestParam(name = "sort", required = false) String sort) {
        PaginationDTO<QuestionDTO> pagination = questionService.list(page, size, search, tag, category, sort);
        List<String> tags = hotTagCache.getHots();
        if (tags == null || tags.isEmpty()) {
            tags = tagService.getDefaultPopularTags(10);
        }
        model.addAttribute("pagination", pagination);
        model.addAttribute("search", search);
        model.addAttribute("tag", tag);
        model.addAttribute("category", category);
        model.addAttribute("tags", tags);
        model.addAttribute("sort", sort);
        model.addAttribute("hotQuestions", questionService.selectTopHot(5));
        model.addAttribute("topContributors", questionService.selectTopContributors(5));
        model.addAttribute("stats", questionService.getCommunityStats());
        return "index";
    }
}
