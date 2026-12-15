package com.whoamizq.codebbs.interceptor;

import com.whoamizq.codebbs.mapper.UserMapper;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.model.UserExample;
import com.whoamizq.codebbs.service.NotificationService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

@Component
public class SessionInterceptor implements HandlerInterceptor {

    private final UserMapper userMapper;
    private final NotificationService notificationService;

    public SessionInterceptor(UserMapper userMapper, NotificationService notificationService) {
        this.userMapper = userMapper;
        this.notificationService = notificationService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        HttpSession session = request.getSession(false);
        User currentUser = session != null ? (User) session.getAttribute("user") : null;

        if (currentUser == null) {
            Cookie[] cookies = request.getCookies();
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if ("token".equals(cookie.getName()) && StringUtils.isNotBlank(cookie.getValue())) {
                        UserExample userExample = new UserExample();
                        userExample.createCriteria().andTokenEqualTo(cookie.getValue());
                        List<User> users = userMapper.selectByExample(userExample);
                        if (!users.isEmpty()) {
                            currentUser = users.get(0);
                            session = request.getSession(true);
                            session.setAttribute("user", currentUser);
                        }
                        break;
                    }
                }
            }
        }

        if (currentUser != null && session != null) {
            Long unreadCount = notificationService.unreadCount(currentUser.getId());
            session.setAttribute("unreadCount", unreadCount);
        }
        return true;
    }
}
