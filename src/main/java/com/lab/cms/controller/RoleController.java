package com.lab.cms.controller;

import com.lab.cms.aspect.LogOperation;
import com.lab.cms.common.Result;
import com.lab.cms.dto.RolePermissionRequest;
import com.lab.cms.dto.RoleSaveRequest;
import com.lab.cms.security.RequirePermission;
import com.lab.cms.service.RoleService;
import com.lab.cms.vo.RoleVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/roles")
public class RoleController {
    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    @RequirePermission("system:role:view")
    public Result<List<RoleVO>> list() {
        return Result.ok(roleService.listAll());
    }

    @GetMapping("/{id}")
    @RequirePermission("system:role:view")
    public Result<RoleVO> detail(@PathVariable Long id) {
        return Result.ok(roleService.detail(id));
    }

    @PostMapping
    @RequirePermission("system:role:create")
    @LogOperation(module = "角色权限", operation = "新增角色", permCode = "system:role:create")
    public Result<RoleVO> create(@Valid @RequestBody RoleSaveRequest request) {
        return Result.ok(roleService.create(request));
    }

    @PutMapping("/{id}")
    @RequirePermission("system:role:update")
    @LogOperation(module = "角色权限", operation = "修改角色", permCode = "system:role:update")
    public Result<RoleVO> update(@PathVariable Long id,
                                 @Valid @RequestBody RoleSaveRequest request) {
        return Result.ok(roleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("system:role:delete")
    @LogOperation(module = "角色权限", operation = "删除角色", permCode = "system:role:delete")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.deleteRole(id);
        return Result.ok();
    }

    @GetMapping("/{id}/permissions")
    @RequirePermission("system:role:view")
    public Result<List<Long>> permissions(@PathVariable Long id) {
        return Result.ok(roleService.permissionIds(id));
    }

    @PutMapping("/{id}/permissions")
    @RequirePermission("system:role:assign-permission")
    @LogOperation(module = "角色权限", operation = "分配权限", permCode = "system:role:assign-permission")
    public Result<Void> assignPermissions(@PathVariable Long id,
                                          @Valid @RequestBody RolePermissionRequest request) {
        roleService.assignPermissions(id, request);
        return Result.ok();
    }
}
