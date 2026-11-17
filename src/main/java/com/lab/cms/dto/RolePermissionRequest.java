package com.lab.cms.dto;

import javax.validation.constraints.NotNull;
import java.util.List;

public class RolePermissionRequest {
    @NotNull(message = "权限列表不能为空")
    private List<Long> permIds;

    public List<Long> getPermIds() { return permIds; }
    public void setPermIds(List<Long> permIds) { this.permIds = permIds; }
}
