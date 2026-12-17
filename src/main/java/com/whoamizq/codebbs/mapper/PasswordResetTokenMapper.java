package com.whoamizq.codebbs.mapper;

import com.whoamizq.codebbs.model.PasswordResetToken;
import org.apache.ibatis.annotations.Param;

public interface PasswordResetTokenMapper {

    int insert(PasswordResetToken token);

    PasswordResetToken selectByToken(@Param("token") String token);

    int markUsed(@Param("id") Long id);
}
