package com.whoamizq.codebbs.model;

import lombok.Data;

@Data
public class PasswordResetToken {
    private Long id;
    private Long userId;
    private String token;
    private Long expiresAt;
    private Boolean used;
    private Long gmtCreate;
}
