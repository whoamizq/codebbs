package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.service.NotificationService;
import com.whoamizq.codebbs.service.QuestionService;
import com.whoamizq.codebbs.service.UserService;
import com.whoamizq.codebbs.storage.StorageProvider;
import com.whoamizq.codebbs.utils.I18nUtil;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Duration;

@Controller
@Slf4j
public class ProfileController {

    private final NotificationService notificationService;
    private final QuestionService questionService;
    private final UserService userService;
    private final StorageProvider storageProvider;
    private final AppProperties appProperties;
    private final I18nUtil i18nUtil;

    public ProfileController(NotificationService notificationService,
                             QuestionService questionService,
                             UserService userService,
                             StorageProvider storageProvider,
                             AppProperties appProperties,
                             I18nUtil i18nUtil) {
        this.notificationService = notificationService;
        this.questionService = questionService;
        this.userService = userService;
        this.storageProvider = storageProvider;
        this.appProperties = appProperties;
        this.i18nUtil = i18nUtil;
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
            model.addAttribute("sectionName", i18nUtil.get("nav.my.posts"));
            PaginationDTO<?> paginationDTO = questionService.list(user.getId(), page, size);
            model.addAttribute("pagination", paginationDTO);
        } else if ("bookmarks".equals(action)) {
            model.addAttribute("section", "bookmarks");
            model.addAttribute("sectionName", i18nUtil.get("nav.my.bookmarks"));
            PaginationDTO<?> paginationDTO = questionService.listBookmarks(user.getId(), page, size);
            model.addAttribute("pagination", paginationDTO);
        } else if ("replies".equals(action)) {
            model.addAttribute("section", "replies");
            model.addAttribute("sectionName", i18nUtil.get("nav.my.replies"));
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
            model.addAttribute("sectionName", i18nUtil.get("nav.settings"));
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
            redirectAttributes.addFlashAttribute("profileError", i18nUtil.get("msg.profile.name.invalid"));
            return "redirect:/profile/settings";
        }
        if (StringUtils.isNotBlank(email) && !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            redirectAttributes.addFlashAttribute("profileError", i18nUtil.get("msg.auth.email.invalid"));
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
                redirectAttributes.addFlashAttribute("profileError", i18nUtil.get("msg.profile.avatar.fail"));
                return "redirect:/profile/settings";
            }
        }

        User updated = userService.updateProfile(user.getId(), name, email, bio, avatarUrl);
        if (updated != null) {
            session.setAttribute("user", updated);
        }
        redirectAttributes.addFlashAttribute("profileSuccess", i18nUtil.get("msg.profile.updated"));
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
            redirectAttributes.addFlashAttribute("passwordError", i18nUtil.get("msg.auth.password.short"));
            return "redirect:/profile/settings";
        }
        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("passwordError", i18nUtil.get("msg.auth.password.mismatch"));
            return "redirect:/profile/settings";
        }

        String newToken = userService.changePassword(user.getId(), oldPassword, newPassword);
        if (newToken == null) {
            redirectAttributes.addFlashAttribute("passwordError", i18nUtil.get("msg.profile.old.password.wrong"));
            return "redirect:/profile/settings";
        }

        User freshUser = userService.getFullUser(user.getId());
        if (freshUser != null) {
            session.setAttribute("user", freshUser);
        }
        ResponseCookie cookie = ResponseCookie.from("token", newToken)
                .httpOnly(true)
                .secure(appProperties.getAuth().isCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofDays(30))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        redirectAttributes.addFlashAttribute("passwordSuccess", i18nUtil.get("msg.profile.password.updated"));
        return "redirect:/profile/settings";
    }
}
