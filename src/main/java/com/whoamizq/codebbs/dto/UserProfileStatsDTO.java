package com.whoamizq.codebbs.dto;

import lombok.Data;

/**
 * Aggregate authoring metrics displayed on public member profile pages (/user/{id}).
 */
@Data
public class UserProfileStatsDTO {
    private long postCount;
    private long totalLikes;
    private long totalViews;
}
