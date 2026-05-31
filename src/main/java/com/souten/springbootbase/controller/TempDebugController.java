package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/temp")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class TempDebugController {

    @Resource
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/tables")
    public Result getTables() {
        List<Map<String, Object>> tables = jdbcTemplate.queryForList(
                "SELECT TABLE_NAME, TABLE_ROWS, TABLE_COMMENT " +
                "FROM INFORMATION_SCHEMA.TABLES " +
                "WHERE TABLE_SCHEMA = 'shopping_platform' " +
                "ORDER BY TABLE_NAME");
        return Result.success(tables);
    }

    @GetMapping("/schema/{tableName}")
    public Result getTableSchema(@PathVariable String tableName) {
        List<Map<String, Object>> columns = jdbcTemplate.queryForList(
                "SELECT COLUMN_NAME, DATA_TYPE, IS_NULLABLE, COLUMN_DEFAULT " +
                "FROM INFORMATION_SCHEMA.COLUMNS " +
                "WHERE TABLE_SCHEMA = 'shopping_platform' AND TABLE_NAME = ? " +
                "ORDER BY ORDINAL_POSITION", tableName);
        return Result.success(columns);
    }

    @PostMapping("/reset-admin-password")
    public Result resetAdminPassword() {
        String newHash = "$2b$10$b.fmiGsleh5TZ0oyQ9IzOuJbrh0XTYiv13aYHaCF8dnFlMq/8aOu.";
        jdbcTemplate.update("UPDATE admin SET password = ? WHERE username = ?", newHash, "admin");
        return Result.success(Map.of("message", "密码已重置为 123456"));
    }
}
