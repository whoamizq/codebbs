package com.whoamizq.codebbs.dto;

import lombok.Data;

@Data
public class CommunityStatsDTO {
    private long totalQuestions;
    private long todayQuestions;
    private long totalComments;
    private long totalUsers;
}
