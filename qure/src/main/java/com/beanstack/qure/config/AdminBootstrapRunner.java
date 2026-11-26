package com.beanstack.qure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.beanstack.qure.identity.application.AdminBootstrapService;

@Component
@ConditionalOnProperty(
        name = "app.bootstrap-admin.enabled",
        havingValue = "true"
)
public class AdminBootstrapRunner implements ApplicationRunner {

    private final AdminBootstrapService bootstrapService;

    @Value("${app.bootstrap-admin.email}")
    private String email;

    @Value("${app.bootstrap-admin.password}")
    private String password;

    public AdminBootstrapRunner(
            AdminBootstrapService bootstrapService
    ) {
        this.bootstrapService = bootstrapService;
    }

    @Override
    public void run(ApplicationArguments args) {

        boolean created = bootstrapService.createInitialAdmin(
                email,
                password
        );

        if (created) {
            System.out.println("Initial admin account created.");
        } else {
            System.out.println(
                    "Admin bootstrap skipped: an account already exists."
            );
        }
    }
}