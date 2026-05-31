package com.souten.springbootbase.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

@Component
public class ReviewTableMigration implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ReviewTableMigration.class);

    @Resource
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        try {
            String nullable = jdbcTemplate.queryForObject(
                "SELECT IS_NULLABLE FROM INFORMATION_SCHEMA.COLUMNS " +
                "WHERE TABLE_SCHEMA = current_schema() AND TABLE_NAME = 'review' AND COLUMN_NAME = 'order_id'",
                String.class
            );
            if ("NO".equals(nullable)) {
                jdbcTemplate.execute("ALTER TABLE review ALTER COLUMN order_id DROP NOT NULL");
                log.info("Migration: review.order_id changed from NOT NULL to NULLABLE");
            } else {
                log.info("Migration: review.order_id is already nullable, skipping");
            }
        } catch (Exception e) {
            log.warn("Migration check for review.order_id failed: {}", e.getMessage());
        }
    }
}
