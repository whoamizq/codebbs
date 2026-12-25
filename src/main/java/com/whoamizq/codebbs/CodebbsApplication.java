package com.whoamizq.codebbs;

import com.whoamizq.codebbs.config.AppProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.whoamizq.codebbs.mapper")
@EnableScheduling
@EnableAsync
@EnableConfigurationProperties(AppProperties.class)
public class CodebbsApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodebbsApplication.class, args);
    }
}
