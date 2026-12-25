package com.whoamizq.codebbs.service;

import com.whoamizq.codebbs.config.AppProperties;
import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.mapper.PasswordResetTokenMapper;
import com.whoamizq.codebbs.mapper.UserExtMapper;
import com.whoamizq.codebbs.mapper.UserMapper;
import com.whoamizq.codebbs.model.PasswordResetToken;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.model.UserExample;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class UserService {

    private static final String TEMP_PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private final SecureRandom secureRandom = new SecureRandom();

    private final UserMapper userMapper;
    private final UserExtMapper userExtMapper;
    private final PasswordResetTokenMapper passwordResetTokenMapper;
    private final AppProperties appProperties;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserMapper userMapper,
                       UserExtMapper userExtMapper,
                       PasswordResetTokenMapper passwordResetTokenMapper,
                       AppProperties appProperties) {
        this(userMapper, userExtMapper, passwordResetTokenMapper, appProperties, null);
    }

    @Autowired
    public UserService(UserMapper userMapper,
                       UserExtMapper userExtMapper,
                       PasswordResetTokenMapper passwordResetTokenMapper,
                       AppProperties appProperties,
                       EmailService emailService) {
        this.userMapper = userMapper;
        this.userExtMapper = userExtMapper;
        this.passwordResetTokenMapper = passwordResetTokenMapper;
        this.appProperties = appProperties;
        this.emailService = emailService;
    }

    public boolean ensureAdminAccount(String username, String name, String email, String rawPassword) {
        if (StringUtils.isAnyBlank(username, rawPassword)) {
            return false;
        }
        User existing = userExtMapper.selectByUsername(username.trim());
        if (existing != null) {
            return false;
        }
        long now = System.currentTimeMillis();
        User admin = new User();
        admin.setUsername(username.trim());
        admin.setPasswordHash(passwordEncoder.encode(rawPassword));
        admin.setName(StringUtils.defaultIfBlank(name, "Community Admin").trim());
        admin.setEmail(StringUtils.trimToNull(email));
        admin.setRole("ADMIN");
        admin.setBio("Community administrator");
        admin.setToken(UUID.randomUUID().toString());
        admin.setAvatarUrl("/images/admin-avatar.png");
        admin.setGmtCreate(now);
        admin.setGmtModified(now);
        userExtMapper.insertLocalUser(admin);
        return true;
    }

    public void createOrUpdateGithubUser(User user) {
        UserExample userExample = new UserExample();
        userExample.createCriteria().andAccountIdEqualTo(user.getAccountId());
        List<User> users = userMapper.selectByExample(userExample);
        long now = System.currentTimeMillis();
        String safeName = StringUtils.defaultIfBlank(user.getName(), "GitHub User");
        String safeAvatar = StringUtils.defaultIfBlank(user.getAvatarUrl(), "/images/default-avatar.png");

        if (users.isEmpty()) {
            user.setName(safeName);
            user.setAvatarUrl(safeAvatar);
            user.setGmtCreate(now);
            user.setGmtModified(now);
            userMapper.insertSelective(user);
        } else {
            User dbUser = users.get(0);
            User updateUser = new User();
            updateUser.setId(dbUser.getId());
            updateUser.setGmtModified(now);
            updateUser.setAvatarUrl(safeAvatar);
            updateUser.setName(safeName);
            updateUser.setBio(user.getBio());
            updateUser.setToken(user.getToken());
            userMapper.updateByPrimaryKeySelective(updateUser);
        }
    }

    public User registerLocalUser(String username, String nickname, String email, String rawPassword) {
        if (userExtMapper.selectByUsername(username.trim()) != null) {
            return null;
        }
        long now = System.currentTimeMillis();
        User user = new User();
        user.setUsername(username.trim());
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setName(StringUtils.defaultIfBlank(nickname, username).trim());
        user.setEmail(StringUtils.trimToNull(email));
        user.setRole("USER");
        user.setToken(UUID.randomUUID().toString());
        user.setAvatarUrl("/images/default-avatar.png");
        user.setGmtCreate(now);
        user.setGmtModified(now);
        userExtMapper.insertLocalUser(user);
        return user;
    }

    public User authenticateLocalUser(String username, String rawPassword) {
        if (StringUtils.isAnyBlank(username, rawPassword)) {
            return null;
        }
        User dbUser = userExtMapper.selectByUsername(username.trim());
        if (dbUser == null || StringUtils.isBlank(dbUser.getPasswordHash())) {
            return null;
        }
        if (!passwordEncoder.matches(rawPassword, dbUser.getPasswordHash())) {
            return null;
        }
        String newToken = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();
        userExtMapper.updateTokenById(dbUser.getId(), newToken, now);
        dbUser.setToken(newToken);
        dbUser.setGmtModified(now);
        return dbUser;
    }

    public User getFullUser(Long userId) {
        return userExtMapper.selectByIdFull(userId);
    }

    public User updateProfile(Long userId, String name, String email, String bio, String avatarUrl) {
        User current = userExtMapper.selectByIdFull(userId);
        if (current == null) {
            return null;
        }
        String safeName = StringUtils.defaultIfBlank(name, current.getName()).trim();
        String safeEmail = StringUtils.trimToNull(email);
        String safeBio = StringUtils.trimToNull(bio);
        String safeAvatar = StringUtils.defaultIfBlank(avatarUrl, current.getAvatarUrl());
        long now = System.currentTimeMillis();
        userExtMapper.updateProfile(userId, safeName, safeEmail, safeBio, safeAvatar, now);
        return userExtMapper.selectByIdFull(userId);
    }

    public String changePassword(Long userId, String oldPassword, String newPassword) {
        User dbUser = userExtMapper.selectByIdFull(userId);
        if (dbUser == null) {
            return null;
        }
        if (StringUtils.isNotBlank(dbUser.getPasswordHash())
                && !passwordEncoder.matches(oldPassword, dbUser.getPasswordHash())) {
            return null;
        }
        String newToken = UUID.randomUUID().toString();
        userExtMapper.updatePasswordAndToken(
                userId, passwordEncoder.encode(newPassword), newToken, System.currentTimeMillis());
        return newToken;
    }

    public String createPasswordResetToken(String username, String email) {
        if (StringUtils.isAnyBlank(username, email)) {
            return null;
        }
        User user = userExtMapper.selectByUsernameAndEmail(username.trim(), email.trim());
        if (user == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        int minutes = Math.max(5, appProperties.getAuth().getResetTokenMinutes());
        String token = UUID.randomUUID().toString().replace("-", "");

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUserId(user.getId());
        resetToken.setToken(token);
        resetToken.setExpiresAt(now + minutes * 60L * 1000L);
        resetToken.setUsed(false);
        resetToken.setGmtCreate(now);
        passwordResetTokenMapper.insert(resetToken);

        String resetPath = "/reset-password?token=" + token;
        log.info("Password reset requested for user '{}' ({}). Reset path: {}",
                user.getUsername(), user.getEmail(), resetPath);
        if (emailService != null) {
            emailService.sendPasswordResetEmail(user.getEmail(), user.getUsername(), resetPath, minutes);
        }
        return token;
    }

    public boolean isValidResetToken(String token) {
        if (StringUtils.isBlank(token)) {
            return false;
        }
        PasswordResetToken record = passwordResetTokenMapper.selectByToken(token.trim());
        return record != null
                && !Boolean.TRUE.equals(record.getUsed())
                && record.getExpiresAt() != null
                && record.getExpiresAt() > System.currentTimeMillis();
    }

    @Transactional
    public boolean resetPasswordByToken(String token, String newPassword) {
        if (StringUtils.isAnyBlank(token, newPassword)) {
            return false;
        }
        PasswordResetToken record = passwordResetTokenMapper.selectByToken(token.trim());
        if (record == null || Boolean.TRUE.equals(record.getUsed())
                || record.getExpiresAt() == null || record.getExpiresAt() <= System.currentTimeMillis()) {
            return false;
        }
        String newLoginToken = UUID.randomUUID().toString();
        userExtMapper.updatePasswordAndToken(
                record.getUserId(), passwordEncoder.encode(newPassword), newLoginToken, System.currentTimeMillis());
        passwordResetTokenMapper.markUsed(record.getId());
        return true;
    }

    public String adminResetPassword(Long targetUserId) {
        User target = userExtMapper.selectByIdFull(targetUserId);
        if (target == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) {
            sb.append(TEMP_PASSWORD_CHARS.charAt(secureRandom.nextInt(TEMP_PASSWORD_CHARS.length())));
        }
        String tempPassword = sb.toString();
        String newLoginToken = UUID.randomUUID().toString();
        userExtMapper.updatePasswordAndToken(
                targetUserId, passwordEncoder.encode(tempPassword), newLoginToken, System.currentTimeMillis());
        return tempPassword;
    }

    public List<User> listUsers(int page, int size) {
        int safeSize = Math.max(1, Math.min(size, 50));
        int offset = Math.max(0, (page - 1) * safeSize);
        return userExtMapper.selectAllUsers(offset, safeSize);
    }

    public PaginationDTO<User> listUsersPaginated(int page, int size) {
        int safeSize = Math.max(1, Math.min(size, 50));
        int safePage = Math.max(1, page);
        long totalCount = userExtMapper.countAllUsers();
        int totalPage = totalCount == 0 ? 0 : (int) ((totalCount + safeSize - 1) / safeSize);
        if (totalPage > 0 && safePage > totalPage) {
            safePage = totalPage;
        }
        PaginationDTO<User> pagination = new PaginationDTO<>();
        pagination.setPagination(totalPage, safePage);
        if (totalPage == 0) {
            pagination.setData(List.of());
            return pagination;
        }
        int offset = (safePage - 1) * safeSize;
        pagination.setData(userExtMapper.selectAllUsers(offset, safeSize));
        return pagination;
    }

    public boolean toggleAdminRole(Long targetUserId, Long operatorUserId) {
        if (targetUserId == null || targetUserId.equals(operatorUserId)) {
            return false;
        }
        User target = userExtMapper.selectByIdFull(targetUserId);
        if (target == null) {
            return false;
        }
        String nextRole = target.isAdmin() ? "USER" : "ADMIN";
        userExtMapper.updateRole(targetUserId, nextRole, System.currentTimeMillis());
        return true;
    }
}
