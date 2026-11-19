package com.lab.cms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.cms.dto.RolePermissionRequest;
import com.lab.cms.dto.RoleSaveRequest;
import com.lab.cms.entity.SysRole;
import com.lab.cms.vo.RoleVO;

import java.util.List;

public interface RoleService extends IService<SysRole> {
    List<RoleVO> listAll();

    RoleVO detail(Long roleId);

    RoleVO create(RoleSaveRequest request);

    RoleVO update(Long roleId, RoleSaveRequest request);

    void deleteRole(Long roleId);

    List<Long> permissionIds(Long roleId);

    void assignPermissions(Long roleId, RolePermissionRequest request);

    SysRole getByCode(String roleCode);
}
