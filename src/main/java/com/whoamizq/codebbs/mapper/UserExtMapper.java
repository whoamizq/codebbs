package com.whoamizq.codebbs.mapper;

import com.whoamizq.codebbs.model.User;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserExtMapper {

    User selectByIdFull(@Param("id") Long id);

    User selectByToken(@Param("token") String token);

    User selectByUsername(@Param("username") String username);

    User selectByUsernameAndEmail(@Param("username") String username, @Param("email") String email);

    List<User> selectByIds(@Param("ids") List<Long> ids);

    List<User> selectAllUsers(@Param("offset") int offset, @Param("limit") int limit);

    long countAllUsers();

    int insertLocalUser(User user);

    int updateTokenById(@Param("id") Long id, @Param("token") String token, @Param("gmtModified") Long gmtModified);

    int updateProfile(@Param("id") Long id,
                      @Param("name") String name,
                      @Param("email") String email,
                      @Param("bio") String bio,
                      @Param("avatarUrl") String avatarUrl,
                      @Param("gmtModified") Long gmtModified);

    int updatePasswordAndToken(@Param("id") Long id,
                               @Param("passwordHash") String passwordHash,
                               @Param("token") String token,
                               @Param("gmtModified") Long gmtModified);

    int updateRole(@Param("id") Long id, @Param("role") String role, @Param("gmtModified") Long gmtModified);
}
