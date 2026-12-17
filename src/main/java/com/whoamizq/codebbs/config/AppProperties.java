package com.whoamizq.codebbs.config;

import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Site site = new Site();
    private Wechat wechat = new Wechat();
    private Github github = new Github();
    private Storage storage = new Storage();
    private Admin admin = new Admin();
    private Auth auth = new Auth();

    @Data
    public static class Admin {
        private boolean enabled = true;
        private String username = "admin";
        private String password = "admin123456";
        private String name = "社区管理员";
        private String email = "admin@codebbs.local";
    }

    @Data
    public static class Auth {
        private int resetTokenMinutes = 15;
        private boolean exposeResetLinkInPage = false;
    }

    @Data
    public static class Site {
        private String name = "CodeBBS 码谈";
        private String subtitle = "AI 实践、技术分享与问题解决社区";
        private String footer = "CodeBBS · Open-Source Tech & AI Community";
        private String githubRepo = "https://github.com/whoamizq/codebbs";
    }

    @Data
    public static class Wechat {
        private boolean enabled = true;
        private String title = "交流与引流 · 联系作者";
        private String description = "扫码添加微信，一起交流 AI 实践与开发问题";
        private String qrcodeUrl = "/images/wechat.jpg";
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
