package com.lab.cms.controller;

import com.lab.cms.common.Result;
import com.lab.cms.dto.LogQueryDTO;
import com.lab.cms.security.RequirePermission;
import com.lab.cms.service.OperationLogService;
import com.lab.cms.vo.LogVO;
import com.lab.cms.common.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/logs")
public class LogController {
    private final OperationLogService operationLogService;

    public LogController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @GetMapping
    @RequirePermission("log:view")
    public Result<PageResult<LogVO>> page(@Valid LogQueryDTO query) {
        return Result.ok(operationLogService.pageQuery(query));
    }

    @GetMapping("/{id}")
    @RequirePermission("log:view")
    public Result<LogVO> detail(@PathVariable Long id) {
        return Result.ok(operationLogService.detail(id));
    }
}
