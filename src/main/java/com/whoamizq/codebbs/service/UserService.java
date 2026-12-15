package com.whoamizq.codebbs.service;

import com.whoamizq.codebbs.mapper.UserExtMapper;
import com.whoamizq.codebbs.mapper.UserMapper;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.model.UserExample;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final UserExtMapper userExtMapper;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserMapper userMapper, UserExtMapper userExtMapper) {
        this.userMapper = userMapper;
        this.userExtMapper = userExtMapper;
    }

    public void createOrUpdateGithubUser(User user) {
        UserExample userExample = new UserExample();
        userExample.createCriteria().andAccountIdEqualTo(user.getAccountId());
        List<User> users = userMapper.selectByExample(userExample);
        long now = System.currentTimeMillis();
        String safeName = StringUtils.defaultIfBlank(user.getName(), "GitHub 用户");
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

    public User registerLocalUser(String username, String nickname, String rawPassword) {
        if (userExtMapper.selectByUsername(username) != null) {
            return null;
        }
        long now = System.currentTimeMillis();
        User user = new User();
        user.setUsername(username.trim());
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setName(StringUtils.defaultIfBlank(nickname, username).trim());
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
}
