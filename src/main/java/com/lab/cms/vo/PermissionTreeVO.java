package com.lab.cms.vo;

import com.lab.cms.entity.SysPermission;

import java.util.ArrayList;
import java.util.List;

public class PermissionTreeVO {
    private Long permId;
    private Long parentId;
    private String permCode;
    private String permName;
    private Integer permType;
    private Integer sort;
    private Integer status;
    private List<PermissionTreeVO> children = new ArrayList<>();

    public static PermissionTreeVO from(SysPermission permission) {
        PermissionTreeVO vo = new PermissionTreeVO();
        vo.setPermId(permission.getPermId());
        vo.setParentId(permission.getParentId());
        vo.setPermCode(permission.getPermCode());
        vo.setPermName(permission.getPermName());
        vo.setPermType(permission.getPermType());
        vo.setSort(permission.getSort());
        vo.setStatus(permission.getStatus());
        return vo;
    }

    public Long getPermId() { return permId; }
    public void setPermId(Long permId) { this.permId = permId; }
    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public String getPermCode() { return permCode; }
    public void setPermCode(String permCode) { this.permCode = permCode; }
    public String getPermName() { return permName; }
    public void setPermName(String permName) { this.permName = permName; }
    public Integer getPermType() { return permType; }
    public void setPermType(Integer permType) { this.permType = permType; }
    public Integer getSort() { return sort; }
    public void setSort(Integer sort) { this.sort = sort; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public List<PermissionTreeVO> getChildren() { return children; }
    public void setChildren(List<PermissionTreeVO> children) { this.children = children; }
}
