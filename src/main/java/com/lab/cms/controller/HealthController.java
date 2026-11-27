package com.lab.cms.controller;

import com.lab.cms.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 部署健康检查：应用是否启动、数据库是否连通。
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {
    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("application", "cms-mis");
        data.put("version", "1.0.0");
        data.put("time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        try (Connection connection = dataSource.getConnection()) {
            data.put("database", connection.isValid(2) ? "UP" : "DOWN");
            data.put("status", "UP");
        } catch (Exception e) {
            data.put("database", "DOWN");
            data.put("status", "DEGRADED");
        }
        return Result.ok(data);
    }
}
