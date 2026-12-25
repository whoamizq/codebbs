package com.whoamizq.codebbs.dto;

import com.whoamizq.codebbs.model.User;
import lombok.Data;

@Data
public class ContributorDTO {
    private Long userId;
    private Long postCount;
    private User user;
}
