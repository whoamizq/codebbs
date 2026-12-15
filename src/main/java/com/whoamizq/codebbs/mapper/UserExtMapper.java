package com.whoamizq.codebbs.mapper;

import com.whoamizq.codebbs.model.User;
import org.apache.ibatis.annotations.Param;

public interface UserExtMapper {

    User selectByUsername(@Param("username") String username);

    int insertLocalUser(User user);

    int updateTokenById(@Param("id") Long id, @Param("token") String token, @Param("gmtModified") Long gmtModified);
}
