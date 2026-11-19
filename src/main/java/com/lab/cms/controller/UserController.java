package com.lab.cms.controller;

import com.lab.cms.aspect.LogOperation;
import com.lab.cms.common.Result;
import com.lab.cms.dto.PasswordResetRequest;
import com.lab.cms.dto.UserCreateRequest;
import com.lab.cms.dto.UserQueryDTO;
import com.lab.cms.dto.UserRoleRequest;
import com.lab.cms.dto.UserStatusRequest;
import com.lab.cms.dto.UserUpdateRequest;
import com.lab.cms.security.LoginUserHolder;
import com.lab.cms.security.RequirePermission;
import com.lab.cms.service.UserService;
import com.lab.cms.common.PageResult;
import com.lab.cms.vo.UserVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @RequirePermission("system:user:view")
    public Result<PageResult<UserVO>> page(@Valid UserQueryDTO query) {
        return Result.ok(userService.pageQuery(query));
    }

    @GetMapping("/{id}")
    @RequirePermission("system:user:view")
    public Result<UserVO> detail(@PathVariable Long id) {
        return Result.ok(userService.detail(id));
    }

    @PostMapping
    @RequirePermission("system:user:create")
    @LogOperation(module = "用户管理", operation = "新增用户", permCode = "system:user:create")
    public Result<UserVO> create(@Valid @RequestBody UserCreateRequest request) {
        return Result.ok(userService.create(request));
    }

    @PutMapping("/{id}")
    @RequirePermission("system:user:update")
    @LogOperation(module = "用户管理", operation = "修改用户", permCode = "system:user:update")
    public Result<UserVO> update(@PathVariable Long id,
                                 @Valid @RequestBody UserUpdateRequest request) {
        return Result.ok(userService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("system:user:delete")
    @LogOperation(module = "用户管理", operation = "删除用户", permCode = "system:user:delete")
    public Result<Void> delete(@PathVariable Long id) {
        userService.deleteUser(id, LoginUserHolder.getUserId());
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    @RequirePermission("system:user:update")
    @LogOperation(module = "用户管理", operation = "启用/禁用用户", permCode = "system:user:update")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody UserStatusRequest request) {
        userService.updateStatus(id, request);
        return Result.ok();
    }

    @PutMapping("/{id}/roles")
    @RequirePermission("system:user:assign-role")
    @LogOperation(module = "用户管理", operation = "分配角色", permCode = "system:user:assign-role")
    public Result<Void> assignRoles(@PathVariable Long id,
                                    @Valid @RequestBody UserRoleRequest request) {
        userService.assignRoles(id, request);
        return Result.ok();
    }

    @PutMapping("/{id}/password")
    @RequirePermission("system:user:update")
    @LogOperation(module = "用户管理", operation = "重置密码", permCode = "system:user:update")
    public Result<Void> resetPassword(@PathVariable Long id,
                                      @Valid @RequestBody PasswordResetRequest request) {
        userService.resetPassword(id, request);
        return Result.ok();
    }
}
