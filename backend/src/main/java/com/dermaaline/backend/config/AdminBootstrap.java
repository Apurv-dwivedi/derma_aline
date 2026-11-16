package com.dermaaline.backend.config;

import com.dermaaline.backend.entity.User;
import com.dermaaline.backend.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
@Configuration
public class AdminBootstrap {

    @Bean
    public CommandLineRunner initAdminUser(UserRepository userRepository, PasswordEncoder passwordEncoder, JdbcTemplate jdbcTemplate) {
        return args -> {
            try {
                // Drop the restrictive check constraint on role column so any enum role can be saved safely
                jdbcTemplate.execute("ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;");
            } catch (Exception e) {
                // Ignore if constraint doesn't exist
            }

            try {
                String adminEmail = "apurvdwivedi2205@gmail.com";
                User admin = userRepository.findByEmail(adminEmail).orElse(null);
                
                String encodedPassword = passwordEncoder.encode("[REDACTED_SECRET]");
                
                if (admin == null) {
                    admin = new User();
                    admin.setEmail(adminEmail);
                    admin.setFullName("Apurv Dwivedi");
                    admin.setPassword(encodedPassword);
                    try {
                        admin.setRole(User.Role.valueOf("SUPER_ADMIN"));
                    } catch (Exception e) {
                        try {
                            admin.setRole(User.Role.valueOf("ADMIN"));
                        } catch (Exception ex) {
                            admin.setRole(User.Role.STAFF);
                        }
                    }
                    userRepository.save(admin);
                    System.out.println("✅ Admin user created successfully!");
                } else {
                    admin.setPassword(encodedPassword);
                    try {
                        admin.setRole(User.Role.valueOf("SUPER_ADMIN"));
                    } catch (Exception e) {
                        try {
                            admin.setRole(User.Role.valueOf("ADMIN"));
                        } catch (Exception ex) {}
                    }
                    userRepository.save(admin);
                    System.out.println("✅ Admin password reset and role synchronized!");
                }
            } catch (Throwable t) {
                System.err.println("⚠️ AdminBootstrap non-fatal notice: " + t.getMessage());
            }
        };
    }
}