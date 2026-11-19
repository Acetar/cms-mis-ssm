package com.lab.cms.controller;

import com.lab.cms.common.Result;
import com.lab.cms.security.RequirePermission;
import com.lab.cms.service.PermissionService;
import com.lab.cms.vo.PermissionTreeVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/permissions")
public class PermissionController {
    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping("/tree")
    @RequirePermission("system:role:view")
    public Result<List<PermissionTreeVO>> tree() {
        return Result.ok(permissionService.tree());
    }
}
