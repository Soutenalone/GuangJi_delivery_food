package com.souten.springbootbase;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Config {
    @Bean
    CommandLineRunner seedTestUsers(JdbcTemplate jdbc) {
        return args -> {
            // Give test users email addresses so they can login
            jdbc.update("UPDATE \"user\" SET email = ? WHERE id = 1 AND (email IS NULL OR email = '')", "user001@test.com");
            jdbc.update("UPDATE \"user\" SET email = ? WHERE id = 2 AND (email IS NULL OR email = '')", "user002@test.com");
            System.out.println("[Seed] Test user emails ensured: user001@test.com, user002@test.com");
        };
    }
}
