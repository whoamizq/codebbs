package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.cache.TagCache;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.enums.CategoryEnum;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.model.Question;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.QuestionService;
import jakarta.servlet.http.HttpSession;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Objects;

@Controller
public class PublishController {

    private final QuestionService questionService;

    public PublishController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @GetMapping("/publish/{id}")
    public String edit(@PathVariable(name = "id") Long id, HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        QuestionDTO question = questionService.getById(id);
        if (!Objects.equals(question.getCreator(), user.getId()) && !user.isAdmin()) {
            throw new CustomizeException(CustomizeErrorCode.INVALID_OPERATION);
        }
        model.addAttribute("title", question.getTitle());
        model.addAttribute("description", question.getDescription());
        model.addAttribute("tag", question.getTag());
        model.addAttribute("category", CategoryEnum.of(question.getCategory()).getCode());
        model.addAttribute("id", question.getId());
        model.addAttribute("tags", TagCache.get());
        return "publish";
    }

    @GetMapping("/publish")
    public String publish(HttpSession session, Model model) {
        if (session.getAttribute("user") == null) {
            return "redirect:/login";
        }
        model.addAttribute("category", CategoryEnum.AI.getCode());
        model.addAttribute("tags", TagCache.get());
        return "publish";
    }

    @PostMapping("/publish")
    public String doPublish(
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "tag", required = false) String tag,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "id", required = false) Long id,
            HttpSession session,
            Model model) {

        model.addAttribute("title", title);
        model.addAttribute("description", description);
        model.addAttribute("tag", tag);
        model.addAttribute("category", CategoryEnum.of(category).getCode());
        model.addAttribute("id", id);
        model.addAttribute("tags", TagCache.get());

        User user = (User) session.getAttribute("user");
        if (user == null) {
            model.addAttribute("error", "请先登录后再发布内容");
            return "publish";
        }
        if (StringUtils.isBlank(title)) {
            model.addAttribute("error", "标题不能为空");
            return "publish";
        }
        if (title.trim().length() > 120) {
            model.addAttribute("error", "标题长度不能超过 120 个字符");
            return "publish";
        }
        if (StringUtils.isBlank(description)) {
            model.addAttribute("error", "正文内容不能为空");
            return "publish";
        }
        if (StringUtils.isBlank(tag)) {
            model.addAttribute("error", "请至少选择一个标签");
            return "publish";
        }

        String normalizedTag = tag.replace("，", ",").trim();
        String invalid = TagCache.filterInvalid(normalizedTag);
        if (StringUtils.isNotBlank(invalid)) {
            model.addAttribute("error", "包含不支持的标签：" + invalid);
            return "publish";
        }

        Question question = new Question();
        question.setTitle(title.trim());
        question.setDescription(description);
        question.setTag(normalizedTag);
        question.setCategory(CategoryEnum.of(category).getCode());
        question.setId(id);
        questionService.createOrUpdate(question, user);
        return "redirect:/";
    }
}
