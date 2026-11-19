package com.lab.cms.entity;

import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("sys_role_permission")
public class SysRolePermission {
    private Long roleId;
    private Long permId;
    private LocalDateTime createTime;

    public SysRolePermission() {
    }

    public SysRolePermission(Long roleId, Long permId) {
        this.roleId = roleId;
        this.permId = permId;
    }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }
    public Long getPermId() { return permId; }
    public void setPermId(Long permId) { this.permId = permId; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
