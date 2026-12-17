package com.whoamizq.codebbs.config;

import com.whoamizq.codebbs.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds a default administrator account on first startup when enabled.
 */
@Component
@Slf4j
public class AdminInitializer implements ApplicationRunner {

    private final AppProperties appProperties;
    private final UserService userService;

    public AdminInitializer(AppProperties appProperties, UserService userService) {
        this.appProperties = appProperties;
        this.userService = userService;
    }

    @Override
    public void run(ApplicationArguments args) {
        AppProperties.Admin admin = appProperties.getAdmin();
        if (!admin.isEnabled()) {
            return;
        }
        boolean created = userService.ensureAdminAccount(
                admin.getUsername(),
                admin.getName(),
                admin.getEmail(),
                admin.getPassword());
        if (created) {
            log.info("Initialized default admin account '{}' (email: {}). Please change the default password after first login!",
                    admin.getUsername(), admin.getEmail());
        }
    }
}
