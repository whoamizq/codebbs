package com.whoamizq.codebbs.service;

import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.model.User;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Optional SMTP email notification service for password reset and reply notifications.
 * Gracefully degrades to no-op when SMTP is disabled or not configured.
 */
@Service
@Slf4j
public class EmailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final AppProperties appProperties;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider, AppProperties appProperties) {
        this.mailSenderProvider = mailSenderProvider;
        this.appProperties = appProperties;
    }

    public boolean isEnabled() {
        return appProperties.getMail().isEnabled() && mailSenderProvider.getIfAvailable() != null;
    }

    public boolean sendPasswordResetEmail(String toEmail, String username, String resetPath, int expireMinutes) {
        if (!isEnabled() || StringUtils.isBlank(toEmail)) {
            return false;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            return false;
        }
        String siteName = appProperties.getSite().getName();
        String resetUrl = buildAbsoluteUrl(resetPath);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(appProperties.getMail().getFrom());
            message.setTo(toEmail.trim());
            message.setSubject("[" + siteName + "] Password Reset / 重置密码链接");
            message.setText(String.format(
                    "Hi %s,%n%n"
                            + "We received a password reset request for your %s account.%n"
                            + "Reset link (valid for %d minutes):%n%s%n%n"
                            + "---%n"
                            + "您好 %s，我们收到了您的 %s 账号重置密码申请。%n"
                            + "请在 %d 分钟内打开下方链接设置新密码：%n%s%n%n"
                            + "If you did not request this, you can safely ignore this email.%n",
                    username, siteName, expireMinutes, resetUrl,
                    username, siteName, expireMinutes, resetUrl));
            sender.send(message);
            log.info("Password reset email sent to {} for user '{}'", toEmail, username);
            return true;
        } catch (Exception e) {
            log.warn("Failed to send password reset email to {}: {}", toEmail, e.getMessage());
            return false;
        }
    }

    @Async
    public void sendReplyNotificationEmail(User receiver, String replierName, String postTitle, Long questionId) {
        if (!isEnabled() || receiver == null || StringUtils.isBlank(receiver.getEmail())) {
            return;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            return;
        }
        String siteName = appProperties.getSite().getName();
        String postUrl = buildAbsoluteUrl("/question/" + questionId);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(appProperties.getMail().getFrom());
            message.setTo(receiver.getEmail().trim());
            message.setSubject("[" + siteName + "] New reply on \"" + postTitle + "\"");
            message.setText(String.format(
                    "Hi %s,%n%n"
                            + "%s replied to \"%s\".%n"
                            + "View the discussion: %s%n%n"
                            + "---%n"
                            + "您好 %s，%s 回复了《%s》。%n"
                            + "点击查看：%s%n",
                    receiver.getName(), replierName, postTitle, postUrl,
                    receiver.getName(), replierName, postTitle, postUrl));
            sender.send(message);
        } catch (Exception e) {
            log.warn("Failed to send reply notification email to {}: {}", receiver.getEmail(), e.getMessage());
        }
    }

    private String buildAbsoluteUrl(String path) {
        String base = StringUtils.defaultIfBlank(appProperties.getMail().getBaseUrl(), "http://localhost:18181")
                .replaceAll("/+$", "");
        String cleanPath = StringUtils.defaultString(path);
        if (!cleanPath.startsWith("/")) {
            cleanPath = "/" + cleanPath;
        }
        return base + cleanPath;
    }
}
