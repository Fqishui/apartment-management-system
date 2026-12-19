package com.apartment.common;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查：确认服务与数据库都可用。
 */
@RestController
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/api/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", "apartment-backend");
        // 顺带验证数据库连接
        Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        data.put("database", one != null && one == 1 ? "UP" : "DOWN");
        return Result.ok(data);
    }
}
