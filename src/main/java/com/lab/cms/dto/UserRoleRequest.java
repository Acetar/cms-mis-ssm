package com.lab.cms.dto;

import javax.validation.constraints.NotNull;
import java.util.List;

public class UserRoleRequest {
    @NotNull(message = "角色列表不能为空")
    private List<Long> roleIds;

    public List<Long> getRoleIds() { return roleIds; }
    public void setRoleIds(List<Long> roleIds) { this.roleIds = roleIds; }
}
