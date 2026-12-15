package com.whoamizq.codebbs.provider;

import com.whoamizq.codebbs.dto.AccessTokenDTO;
import com.whoamizq.codebbs.dto.GithubUser;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * GitHub OAuth client built on Spring 6 RestClient (no OkHttp / Fastjson dependency).
 */
@Component
@Slf4j
public class GithubProvider {

    private final RestClient restClient;

    public GithubProvider(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public String getAccessToken(AccessTokenDTO accessTokenDTO) {
        try {
            Map<String, Object> body = restClient.post()
                    .uri("https://github.com/login/oauth/access_token")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(accessTokenDTO)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (body != null && body.get("access_token") instanceof String token && StringUtils.isNotBlank(token)) {
                return token;
            }
            log.warn("GitHub OAuth access_token exchange returned unexpected body: {}", body);
        } catch (Exception e) {
            log.error("Failed to exchange GitHub OAuth access token", e);
        }
        return null;
    }

    public GithubUser getUser(String accessToken) {
        if (StringUtils.isBlank(accessToken)) {
            return null;
        }
        try {
            return restClient.get()
                    .uri("https://api.github.com/user")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .header(HttpHeaders.USER_AGENT, "CodeBBS")
                    .retrieve()
                    .body(GithubUser.class);
        } catch (Exception e) {
            log.error("Failed to fetch GitHub user profile", e);
            return null;
        }
    }
}
