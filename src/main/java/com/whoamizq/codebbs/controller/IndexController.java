package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.cache.HotTagCache;
import com.whoamizq.codebbs.cache.TagCache;
import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.service.QuestionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class IndexController {

    private final QuestionService questionService;
    private final HotTagCache hotTagCache;

    public IndexController(QuestionService questionService, HotTagCache hotTagCache) {
        this.questionService = questionService;
        this.hotTagCache = hotTagCache;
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
            tags = TagCache.get().get(0).getTags().subList(0, Math.min(10, TagCache.get().get(0).getTags().size()));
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
