package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.dto.AccessTokenDTO;
import com.whoamizq.codebbs.dto.GithubUser;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.provider.GithubProvider;
import com.whoamizq.codebbs.service.UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.UUID;

/**
 * Authentication controller supporting local login/register, password reset, and optional GitHub OAuth.
 */
@Controller
@Slf4j
public class AuthorizeController {

    private static final String OAUTH_STATE_SESSION_KEY = "github_oauth_state";
    private static final int COOKIE_MAX_AGE_SECONDS = 60 * 60 * 24 * 30;

    private final GithubProvider githubProvider;
    private final UserService userService;
    private final AppProperties appProperties;

    public AuthorizeController(GithubProvider githubProvider, UserService userService, AppProperties appProperties) {
        this.githubProvider = githubProvider;
        this.userService = userService;
        this.appProperties = appProperties;
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (session.getAttribute("user") != null) {
            return "redirect:/";
        }
        return "login";
    }

    @PostMapping("/login")
    public String doLogin(
            @RequestParam("username") String username,
            @RequestParam("password") String password,
            HttpSession session,
            HttpServletResponse response,
            Model model) {

        User user = userService.authenticateLocalUser(username, password);
        if (user == null) {
            model.addAttribute("error", "用户名或密码错误");
            model.addAttribute("username", username);
            return "login";
        }
        establishSession(user, session, response);
        return "redirect:/";
    }

    @GetMapping("/register")
    public String registerPage(HttpSession session) {
        if (session.getAttribute("user") != null) {
            return "redirect:/";
        }
        return "register";
    }

    @PostMapping("/register")
    public String doRegister(
            @RequestParam("username") String username,
            @RequestParam(value = "nickname", required = false) String nickname,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam("password") String password,
            @RequestParam("confirmPassword") String confirmPassword,
            HttpSession session,
            HttpServletResponse response,
            Model model) {

        model.addAttribute("username", username);
        model.addAttribute("nickname", nickname);
        model.addAttribute("email", email);

        if (StringUtils.isBlank(username) || !username.trim().matches("^[a-zA-Z0-9_-]{3,24}$")) {
            model.addAttribute("error", "用户名需为 3-24 位字母、数字、下划线或连字符");
            return "register";
        }
        if (StringUtils.isNotBlank(email) && !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            model.addAttribute("error", "邮箱格式不正确");
            return "register";
        }
        if (StringUtils.isBlank(password) || password.length() < 6) {
            model.addAttribute("error", "密码长度不能少于 6 位");
            return "register";
        }
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "两次输入的密码不一致");
            return "register";
        }

        User user = userService.registerLocalUser(username, nickname, email, password);
        if (user == null) {
            model.addAttribute("error", "该用户名已被注册");
            return "register";
        }
        establishSession(user, session, response);
        return "redirect:/";
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String doForgotPassword(
            @RequestParam("username") String username,
            @RequestParam("email") String email,
            Model model) {

        model.addAttribute("username", username);
        model.addAttribute("email", email);
        if (StringUtils.isAnyBlank(username, email)) {
            model.addAttribute("error", "请输入用户名和绑定邮箱");
            return "forgot-password";
        }

        String token = userService.createPasswordResetToken(username, email);
        if (token == null) {
            model.addAttribute("error", "用户名与绑定邮箱不匹配，或该账号尚未绑定邮箱（可联系管理员在后台重置）");
            return "forgot-password";
        }

        model.addAttribute("success", "重置请求已生成（有效期 " + appProperties.getAuth().getResetTokenMinutes()
                + " 分钟）。请在服务端日志查看重置链接，或直接由管理员协助处理。");
        if (appProperties.getAuth().isExposeResetLinkInPage()) {
            model.addAttribute("resetLink", "/reset-password?token=" + token);
        }
        return "forgot-password";
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam(value = "token", required = false) String token, Model model) {
        if (!userService.isValidResetToken(token)) {
            model.addAttribute("invalidToken", true);
            model.addAttribute("error", "重置链接无效或已过期，请重新申请找回密码。");
        } else {
            model.addAttribute("token", token);
        }
        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String doResetPassword(
            @RequestParam("token") String token,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            Model model) {

        model.addAttribute("token", token);
        if (StringUtils.isBlank(newPassword) || newPassword.length() < 6) {
            model.addAttribute("error", "新密码长度不能少于 6 位");
            return "reset-password";
        }
        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("error", "两次输入的新密码不一致");
            return "reset-password";
        }

        boolean ok = userService.resetPasswordByToken(token, newPassword);
        if (!ok) {
            model.addAttribute("invalidToken", true);
            model.addAttribute("error", "重置链接无效或已过期，请重新申请。");
            return "reset-password";
        }
        return "redirect:/login?resetSuccess=true";
    }

    @GetMapping("/oauth/github")
    public String redirectToGithub(HttpSession session) {
        AppProperties.Github github = appProperties.getGithub();
        if (!github.isEnabled()) {
            return "redirect:/login?oauthDisabled=true";
        }
        String state = UUID.randomUUID().toString();
        session.setAttribute(OAUTH_STATE_SESSION_KEY, state);
        String authorizeUrl = UriComponentsBuilder.fromUriString("https://github.com/login/oauth/authorize")
                .queryParam("client_id", github.getClientId())
                .queryParam("redirect_uri", github.getRedirectUri())
                .queryParam("scope", "read:user")
                .queryParam("state", state)
                .build()
                .toUriString();
        return "redirect:" + authorizeUrl;
    }

    @GetMapping("/callback")
    public String callback(
            @RequestParam(name = "code", required = false) String githubCode,
            @RequestParam(name = "state", required = false) String state,
            HttpSession session,
            HttpServletResponse response) {

        AppProperties.Github github = appProperties.getGithub();
        if (!github.isEnabled() || StringUtils.isBlank(githubCode)) {
            return "redirect:/login";
        }

        String expectedState = (String) session.getAttribute(OAUTH_STATE_SESSION_KEY);
        session.removeAttribute(OAUTH_STATE_SESSION_KEY);
        if (StringUtils.isNotBlank(expectedState) && !expectedState.equals(state)) {
            log.warn("GitHub OAuth state mismatch");
            return "redirect:/login";
        }

        AccessTokenDTO accessTokenDTO = new AccessTokenDTO();
        accessTokenDTO.setClient_id(github.getClientId());
        accessTokenDTO.setClient_secret(github.getClientSecret());
        accessTokenDTO.setCode(githubCode);
        accessTokenDTO.setRedirect_uri(github.getRedirectUri());
        accessTokenDTO.setState(state);

        String accessToken = githubProvider.getAccessToken(accessTokenDTO);
        GithubUser githubUser = githubProvider.getUser(accessToken);
        if (githubUser != null && githubUser.getId() != null) {
            User user = new User();
            String token = UUID.randomUUID().toString();
            user.setToken(token);
            user.setName(StringUtils.defaultIfBlank(githubUser.getName(), githubUser.getLogin()));
            user.setAccountId(String.valueOf(githubUser.getId()));
            user.setAvatarUrl(githubUser.getAvatarUrl());
            user.setBio(githubUser.getBio());
            userService.createOrUpdateGithubUser(user);

            Cookie cookie = new Cookie("token", token);
            cookie.setPath("/");
            cookie.setHttpOnly(true);
            cookie.setMaxAge(COOKIE_MAX_AGE_SECONDS);
            response.addCookie(cookie);
            return "redirect:/";
        }

        log.error("GitHub OAuth callback failed to fetch user profile");
        return "redirect:/login?oauthError=true";
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        Cookie cookie = new Cookie("token", "");
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(0);
        response.addCookie(cookie);
        return "redirect:/";
    }

    private void establishSession(User user, HttpSession session, HttpServletResponse response) {
        session.setAttribute("user", user);
        Cookie cookie = new Cookie("token", user.getToken());
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(COOKIE_MAX_AGE_SECONDS);
        response.addCookie(cookie);
    }
}
