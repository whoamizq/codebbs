package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.annotation.RateLimit;
import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.dto.AccessTokenDTO;
import com.whoamizq.codebbs.dto.GithubUser;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.provider.GithubProvider;
import com.whoamizq.codebbs.service.UserService;
import com.whoamizq.codebbs.utils.I18nUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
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
    private final I18nUtil i18nUtil;

    public AuthorizeController(GithubProvider githubProvider,
                               UserService userService,
                               AppProperties appProperties,
                               I18nUtil i18nUtil) {
        this.githubProvider = githubProvider;
        this.userService = userService;
        this.appProperties = appProperties;
        this.i18nUtil = i18nUtil;
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (session.getAttribute("user") != null) {
            return "redirect:/";
        }
        return "login";
    }

    @RateLimit(key = "login", maxRequests = 15, windowSeconds = 60)
    @PostMapping("/login")
    public String doLogin(
            @RequestParam("username") String username,
            @RequestParam("password") String password,
            HttpSession session,
            HttpServletResponse response,
            Model model) {

        User user = userService.authenticateLocalUser(username, password);
        if (user == null) {
            model.addAttribute("error", i18nUtil.get("msg.auth.invalid.credentials"));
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

    @RateLimit(key = "register", maxRequests = 5, windowSeconds = 300)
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
            model.addAttribute("error", i18nUtil.get("msg.auth.username.invalid"));
            return "register";
        }
        if (StringUtils.isNotBlank(email) && !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            model.addAttribute("error", i18nUtil.get("msg.auth.email.invalid"));
            return "register";
        }
        if (StringUtils.isBlank(password) || password.length() < 6) {
            model.addAttribute("error", i18nUtil.get("msg.auth.password.short"));
            return "register";
        }
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", i18nUtil.get("msg.auth.password.mismatch"));
            return "register";
        }

        User user = userService.registerLocalUser(username, nickname, email, password);
        if (user == null) {
            model.addAttribute("error", i18nUtil.get("msg.auth.username.taken"));
            return "register";
        }
        establishSession(user, session, response);
        return "redirect:/";
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "forgot-password";
    }

    @RateLimit(key = "forgot_pwd", maxRequests = 5, windowSeconds = 300)
    @PostMapping("/forgot-password")
    public String doForgotPassword(
            @RequestParam("username") String username,
            @RequestParam("email") String email,
            Model model) {

        model.addAttribute("username", username);
        model.addAttribute("email", email);
        if (StringUtils.isAnyBlank(username, email)) {
            model.addAttribute("error", i18nUtil.get("msg.auth.forgot.empty"));
            return "forgot-password";
        }

        String token = userService.createPasswordResetToken(username, email);
        if (token == null) {
            model.addAttribute("error", i18nUtil.get("msg.auth.forgot.mismatch"));
            return "forgot-password";
        }

        model.addAttribute("success", i18nUtil.get("msg.auth.forgot.sent", appProperties.getAuth().getResetTokenMinutes()));
        if (appProperties.getAuth().isExposeResetLinkInPage()) {
            model.addAttribute("resetLink", "/reset-password?token=" + token);
        }
        return "forgot-password";
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam(value = "token", required = false) String token, Model model) {
        if (!userService.isValidResetToken(token)) {
            model.addAttribute("invalidToken", true);
            model.addAttribute("error", i18nUtil.get("msg.auth.reset.invalid"));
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
            model.addAttribute("error", i18nUtil.get("msg.auth.password.short"));
            return "reset-password";
        }
        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("error", i18nUtil.get("msg.auth.password.mismatch"));
            return "reset-password";
        }

        boolean ok = userService.resetPasswordByToken(token, newPassword);
        if (!ok) {
            model.addAttribute("invalidToken", true);
            model.addAttribute("error", i18nUtil.get("msg.auth.reset.invalid"));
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

            addAuthCookie(response, token, COOKIE_MAX_AGE_SECONDS);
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
        addAuthCookie(response, "", 0);
        return "redirect:/";
    }

    private void establishSession(User user, HttpSession session, HttpServletResponse response) {
        session.setAttribute("user", user);
        addAuthCookie(response, user.getToken(), COOKIE_MAX_AGE_SECONDS);
    }

    private void addAuthCookie(HttpServletResponse response, String token, int maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from("token", StringUtils.defaultString(token))
                .httpOnly(true)
                .secure(appProperties.getAuth().isCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofSeconds(maxAgeSeconds))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
