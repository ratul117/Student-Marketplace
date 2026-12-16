package com.marketplace.marketplace_web.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class AdminRoleBootstrap implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final String adminEmail;
    public AdminRoleBootstrap(JdbcTemplate jdbc, @Value("${marketplace.admin-email:admin01@email.com}") String adminEmail) {
        this.jdbc = jdbc; this.adminEmail = adminEmail.trim();
    }
    @Override public void run(ApplicationArguments args) {
        jdbc.update("update users set role='ADMIN' where lower(email)=lower(?)", adminEmail);
    }
}
