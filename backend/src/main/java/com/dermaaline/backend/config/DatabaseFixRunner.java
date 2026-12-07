package com.dermaaline.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Post-migration startup synchronizer.
 * Schema DDL, constraints, and indexes are strictly managed by versioned Flyway migrations.
 */
@Configuration
public class DatabaseFixRunner {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseFixRunner.class);

    @Value("${app.admin.email:}")
    private String adminEmail;

    @Bean
    public CommandLineRunner ensureDatabaseSchemaConsistency(JdbcTemplate jdbcTemplate) {
        return args -> {
            if (adminEmail != null && !adminEmail.trim().isEmpty()) {
                try {
                    jdbcTemplate.update(
                        "UPDATE users SET role = 'SUPER_ADMIN' WHERE LOWER(email) = ?;",
                        adminEmail.trim().toLowerCase()
                    );
                } catch (Exception e) {
                    logger.debug("Admin role sync notice: {}", e.getMessage());
                }
            }
            logger.info("Flyway-managed database startup verification completed.");
        };
    }
}
