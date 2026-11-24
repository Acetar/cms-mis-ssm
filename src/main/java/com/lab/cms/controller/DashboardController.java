package com.lab.cms.controller;

import com.lab.cms.common.Result;
import com.lab.cms.security.LoginUserHolder;
import com.lab.cms.service.DashboardService;
import com.lab.cms.vo.DashboardVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/stats")
    public Result<DashboardVO> stats() {
        return Result.ok(dashboardService.stats(LoginUserHolder.get()));
    }
}
