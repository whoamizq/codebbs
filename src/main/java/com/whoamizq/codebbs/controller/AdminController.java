package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.QuestionService;
import com.whoamizq.codebbs.service.TagService;
import com.whoamizq.codebbs.service.UserService;
import com.whoamizq.codebbs.utils.I18nUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final QuestionService questionService;
    private final UserService userService;
    private final TagService tagService;
    private final I18nUtil i18nUtil;

    public AdminController(QuestionService questionService,
                           UserService userService,
                           TagService tagService,
                           I18nUtil i18nUtil) {
        this.questionService = questionService;
        this.userService = userService;
        this.tagService = tagService;
        this.i18nUtil = i18nUtil;
    }

    @GetMapping
    public String dashboard(HttpSession session,
                            @RequestParam(name = "tab", defaultValue = "posts") String tab,
                            @RequestParam(name = "page", defaultValue = "1") Integer page,
                            Model model) {
        requireAdmin(session);
        model.addAttribute("tab", tab);
        model.addAttribute("stats", questionService.getCommunityStats());
        if ("users".equals(tab)) {
            PaginationDTO<User> usersPagination = userService.listUsersPaginated(page, 20);
            model.addAttribute("usersPagination", usersPagination);
            model.addAttribute("users", usersPagination.getData());
        } else if ("tags".equals(tab)) {
            model.addAttribute("communityTags", tagService.listAllTags());
            model.addAttribute("tagCategories", TagService.CATEGORY_KEYS);
        } else {
            PaginationDTO<QuestionDTO> pagination = questionService.list(page, 20, null, null, null, "new");
            model.addAttribute("pagination", pagination);
        }
        return "admin";
    }

    @PostMapping("/questions/{id}/pin")
    public String togglePin(@PathVariable("id") Long id,
                            @RequestParam(value = "redirect", defaultValue = "/admin") String redirect,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        requireAdmin(session);
        questionService.togglePinned(id);
        redirectAttributes.addFlashAttribute("adminMessage", i18nUtil.get("msg.admin.pin.updated"));
        return "redirect:" + safeRedirect(redirect);
    }

    @PostMapping("/questions/{id}/feature")
    public String toggleFeature(@PathVariable("id") Long id,
                                @RequestParam(value = "redirect", defaultValue = "/admin") String redirect,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        requireAdmin(session);
        questionService.toggleFeatured(id);
        redirectAttributes.addFlashAttribute("adminMessage", i18nUtil.get("msg.admin.feature.updated"));
        return "redirect:" + safeRedirect(redirect);
    }

    @PostMapping("/questions/{id}/delete")
    public String deleteQuestion(@PathVariable("id") Long id,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User admin = requireAdmin(session);
        questionService.deleteQuestion(id, admin);
        redirectAttributes.addFlashAttribute("adminMessage", i18nUtil.get("msg.admin.post.deleted"));
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}/role")
    public String toggleUserRole(@PathVariable("id") Long id,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User admin = requireAdmin(session);
        boolean ok = userService.toggleAdminRole(id, admin.getId());
        redirectAttributes.addFlashAttribute("adminMessage",
                i18nUtil.get(ok ? "msg.admin.role.updated" : "msg.admin.role.self"));
        return "redirect:/admin?tab=users";
    }

    @PostMapping("/users/{id}/reset-password")
    public String resetUserPassword(@PathVariable("id") Long id,
                                    HttpSession session,
                                    RedirectAttributes redirectAttributes) {
        requireAdmin(session);
        String tempPassword = userService.adminResetPassword(id);
        if (tempPassword != null) {
            redirectAttributes.addFlashAttribute("adminMessage", i18nUtil.get("msg.admin.pwd.reset", tempPassword));
        }
        return "redirect:/admin?tab=users";
    }

    @PostMapping("/tags")
    public String addTag(@RequestParam("name") String name,
                         @RequestParam("categoryKey") String categoryKey,
                         @RequestParam(value = "sortOrder", required = false) Integer sortOrder,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        requireAdmin(session);
        String errorKey = tagService.addTag(name, categoryKey, sortOrder);
        if (errorKey != null) {
            redirectAttributes.addFlashAttribute("adminMessage", i18nUtil.get(errorKey));
        } else {
            redirectAttributes.addFlashAttribute("adminMessage", i18nUtil.get("msg.admin.tag.added"));
        }
        return "redirect:/admin?tab=tags";
    }

    @PostMapping("/tags/{id}/delete")
    public String deleteTag(@PathVariable("id") Long id,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        requireAdmin(session);
        tagService.deleteTag(id);
        redirectAttributes.addFlashAttribute("adminMessage", i18nUtil.get("msg.admin.tag.deleted"));
        return "redirect:/admin?tab=tags";
    }

    private User requireAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !user.isAdmin()) {
            throw new CustomizeException(CustomizeErrorCode.INVALID_OPERATION);
        }
        return user;
    }

    private String safeRedirect(String redirect) {
        if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
            return redirect;
        }
        return "/admin";
    }
}
