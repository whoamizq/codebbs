package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.NotificationService;
import com.whoamizq.codebbs.service.QuestionService;
import com.whoamizq.codebbs.service.UserService;
import com.whoamizq.codebbs.storage.StorageProvider;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@Slf4j
public class ProfileController {

    private final NotificationService notificationService;
    private final QuestionService questionService;
    private final UserService userService;
    private final StorageProvider storageProvider;

    public ProfileController(NotificationService notificationService,
                             QuestionService questionService,
                             UserService userService,
                             StorageProvider storageProvider) {
        this.notificationService = notificationService;
        this.questionService = questionService;
        this.userService = userService;
        this.storageProvider = storageProvider;
    }

    @GetMapping("/profile/{action}")
    public String profile(@PathVariable(name = "action") String action,
                          Model model,
                          HttpSession session,
                          @RequestParam(name = "page", defaultValue = "1") Integer page,
                          @RequestParam(name = "size", defaultValue = "10") Integer size) {

        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }

        if ("questions".equals(action)) {
            model.addAttribute("section", "questions");
            model.addAttribute("sectionName", "我的发布");
            PaginationDTO<?> paginationDTO = questionService.list(user.getId(), page, size);
            model.addAttribute("pagination", paginationDTO);
        } else if ("bookmarks".equals(action)) {
            model.addAttribute("section", "bookmarks");
            model.addAttribute("sectionName", "我的收藏");
            PaginationDTO<?> paginationDTO = questionService.listBookmarks(user.getId(), page, size);
            model.addAttribute("pagination", paginationDTO);
        } else if ("replies".equals(action)) {
            model.addAttribute("section", "replies");
            model.addAttribute("sectionName", "最新回复");
            PaginationDTO<?> paginationDTO = notificationService.list(user.getId(), page, size);
            model.addAttribute("pagination", paginationDTO);
        } else if ("settings".equals(action)) {
            User freshUser = userService.getFullUser(user.getId());
            if (freshUser != null) {
                session.setAttribute("user", freshUser);
                model.addAttribute("profileUser", freshUser);
            } else {
                model.addAttribute("profileUser", user);
            }
            model.addAttribute("section", "settings");
            model.addAttribute("sectionName", "个人资料与安全设置");
        } else {
            return "redirect:/profile/questions";
        }
        return "profile";
    }

    @PostMapping("/profile/settings/info")
    public String updateProfile(
            @RequestParam("name") String name,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "bio", required = false) String bio,
            @RequestParam(value = "avatarFile", required = false) MultipartFile avatarFile,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }

        if (StringUtils.isBlank(name) || name.trim().length() > 50) {
            redirectAttributes.addFlashAttribute("profileError", "昵称不能为空且不超过 50 个字符");
            return "redirect:/profile/settings";
        }
        if (StringUtils.isNotBlank(email) && !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            redirectAttributes.addFlashAttribute("profileError", "邮箱格式不正确");
            return "redirect:/profile/settings";
        }

        String avatarUrl = user.getAvatarUrl();
        if (avatarFile != null && !avatarFile.isEmpty()) {
            try {
                avatarUrl = storageProvider.upload(
                        avatarFile.getInputStream(),
                        avatarFile.getSize(),
                        avatarFile.getContentType(),
                        avatarFile.getOriginalFilename());
            } catch (Exception e) {
                log.error("Failed to upload avatar for user {}", user.getId(), e);
                redirectAttributes.addFlashAttribute("profileError", "头像上传失败（仅支持 5MB 以内的 jpg/png/gif/webp）");
                return "redirect:/profile/settings";
            }
        }

        User updated = userService.updateProfile(user.getId(), name, email, bio, avatarUrl);
        if (updated != null) {
            session.setAttribute("user", updated);
        }
        redirectAttributes.addFlashAttribute("profileSuccess", "个人资料已更新");
        return "redirect:/profile/settings";
    }

    @PostMapping("/profile/settings/password")
    public String changePassword(
            @RequestParam(value = "oldPassword", required = false) String oldPassword,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            HttpSession session,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {

        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }

        if (StringUtils.isBlank(newPassword) || newPassword.length() < 6) {
            redirectAttributes.addFlashAttribute("passwordError", "新密码长度不能少于 6 位");
            return "redirect:/profile/settings";
        }
        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("passwordError", "两次输入的新密码不一致");
            return "redirect:/profile/settings";
        }

        String newToken = userService.changePassword(user.getId(), oldPassword, newPassword);
        if (newToken == null) {
            redirectAttributes.addFlashAttribute("passwordError", "当前密码不正确");
            return "redirect:/profile/settings";
        }

        User freshUser = userService.getFullUser(user.getId());
        if (freshUser != null) {
            session.setAttribute("user", freshUser);
        }
        Cookie cookie = new Cookie("token", newToken);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(60 * 60 * 24 * 30);
        response.addCookie(cookie);

        redirectAttributes.addFlashAttribute("passwordSuccess", "密码已修改成功");
        return "redirect:/profile/settings";
    }
}
