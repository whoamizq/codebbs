package com.whoamizq.codebbs.model;

import lombok.Data;

/**
 * Database-backed community tag entity managed in /admin?tab=tags.
 */
@Data
public class CommunityTag {
    private Long id;
    private String name;
    private String categoryKey;
    private Integer sortOrder;
    private Long gmtCreate;
}
