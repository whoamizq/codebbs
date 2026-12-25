package com.whoamizq.codebbs.config;

import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Site site = new Site();
    private Github github = new Github();
    private Storage storage = new Storage();
    private Admin admin = new Admin();
    private Auth auth = new Auth();
    private Mail mail = new Mail();
    private Ai ai = new Ai();

    @Data
    public static class Mail {
        private boolean enabled = false;
        private String from = "noreply@codebbs.local";
        private String baseUrl = "http://localhost:18181";
    }

    @Data
    public static class Ai {
        private boolean enabled = false;
        private String baseUrl = "https://api.deepseek.com/v1";
        private String apiKey;
        private String model = "deepseek-chat";
        private int timeoutSeconds = 30;

        public boolean isReady() {
            return enabled && StringUtils.isNotBlank(baseUrl) && StringUtils.isNotBlank(model);
        }
    }

    @Data
    public static class Admin {
        private boolean enabled = true;
        private String username = "admin";
        private String password = "admin123456";
        private String name = "Community Admin";
        private String email = "admin@codebbs.local";
    }

    @Data
    public static class Auth {
        private int resetTokenMinutes = 15;
        private boolean exposeResetLinkInPage = false;
        private boolean cookieSecure = false;
    }

    @Data
    public static class Site {
        private String name = "CodeBBS";
        private String subtitle = "Open-source AI & Engineering Community";
        private String footer = "CodeBBS · Open-Source AI & Tech Community";
        private String githubRepo = "https://github.com/whoamizq/codebbs";
        private String baseUrl = "http://localhost:18181";

        public String getNormalizedBaseUrl() {
            String raw = StringUtils.defaultIfBlank(baseUrl, "http://localhost:18181").trim();
            return raw.endsWith("/") ? raw.substring(0, raw.length() - 1) : raw;
        }
    }

    @Data
    public static class Github {
        private String clientId;
        private String clientSecret;
        private String redirectUri = "http://localhost:18181/callback";

        public boolean isEnabled() {
            return StringUtils.isNotBlank(clientId) && StringUtils.isNotBlank(clientSecret);
        }
    }

    @Data
    public static class Storage {
        private String type = "mysql";
        private long maxSizeBytes = 5 * 1024 * 1024L;
        private Mysql mysql = new Mysql();
        private Local local = new Local();
        private S3 s3 = new S3();

        @Data
        public static class Mysql {
            private String urlPrefix = "/files";
        }

        @Data
        public static class Local {
            private String dir = "./uploads";
            private String urlPrefix = "/uploads";
        }

        @Data
        public static class S3 {
            private String endpoint;
            private String region = "us-east-1";
            private String bucket;
            private String accessKey;
            private String secretKey;
            private String publicUrlPrefix;
            private boolean pathStyleAccess = true;
        }
    }
}
