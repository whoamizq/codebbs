package com.whoamizq.codebbs.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class GithubUser {
    private Long id;
    private String login;
    private String name;
    private String bio;
    @JsonProperty("avatar_url")
    private String avatarUrl;
}
