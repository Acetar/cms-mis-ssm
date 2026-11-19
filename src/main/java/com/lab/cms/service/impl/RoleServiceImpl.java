package com.lab.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.common.RoleConstants;
import com.lab.cms.dto.RolePermissionRequest;
import com.lab.cms.dto.RoleSaveRequest;
import com.lab.cms.entity.SysPermission;
import com.lab.cms.entity.SysRole;
import com.lab.cms.entity.SysRolePermission;
import com.lab.cms.mapper.SysPermissionMapper;
import com.lab.cms.mapper.SysRoleMapper;
import com.lab.cms.mapper.SysRolePermissionMapper;
import com.lab.cms.security.SessionRegistry;
import com.lab.cms.service.RoleService;
import com.lab.cms.vo.RoleVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class RoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements RoleService {
    private static final Set<String> BUILT_IN = new HashSet<>(Arrays.asList(
            RoleConstants.SUPER_ADMIN, RoleConstants.EDITOR,
            RoleConstants.AUDITOR, RoleConstants.AUTHOR));

    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysPermissionMapper permissionMapper;

    public RoleServiceImpl(SysRolePermissionMapper rolePermissionMapper,
                           SysPermissionMapper permissionMapper) {
        this.rolePermissionMapper = rolePermissionMapper;
        this.permissionMapper = permissionMapper;
    }

    @Override
    public List<RoleVO> listAll() {
        return baseMapper.selectList(new LambdaQueryWrapper<SysRole>()
                        .orderByAsc(SysRole::getSort).orderByAsc(SysRole::getRoleId))
                .stream().map(RoleVO::from).collect(Collectors.toList());
    }

    @Override
    public RoleVO detail(Long roleId) {
        return RoleVO.from(requireRole(roleId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RoleVO create(RoleSaveRequest request) {
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, request.getRoleCode().trim()));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "角色编码已存在");
        }
        SysRole role = new SysRole();
        apply(role, request);
        baseMapper.insert(role);
        return RoleVO.from(role);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RoleVO update(Long roleId, RoleSaveRequest request) {
        SysRole role = requireRole(roleId);
        if (BUILT_IN.contains(role.getRoleCode())
                && !role.getRoleCode().equals(request.getRoleCode().trim())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "内置角色编码不可修改");
        }
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, request.getRoleCode().trim())
                .ne(SysRole::getRoleId, roleId));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "角色编码已存在");
        }
        apply(role, request);
        baseMapper.updateById(role);
        return RoleVO.from(role);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRole(Long roleId) {
        SysRole role = requireRole(roleId);
        if (BUILT_IN.contains(role.getRoleCode())) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "内置角色不可删除");
        }
        List<Long> userIds = baseMapper.selectUserIdsByRoleId(roleId);
        if (userIds != null && !userIds.isEmpty()) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "该角色仍绑定用户，无法删除");
        }
        role.setRoleCode(role.getRoleCode() + "#deleted#" + roleId);
        baseMapper.updateById(role);
        baseMapper.deleteById(roleId);
    }

    @Override
    public List<Long> permissionIds(Long roleId) {
        requireRole(roleId);
        return rolePermissionMapper.selectList(new LambdaQueryWrapper<SysRolePermission>()
                        .eq(SysRolePermission::getRoleId, roleId))
                .stream().map(SysRolePermission::getPermId).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignPermissions(Long roleId, RolePermissionRequest request) {
        requireRole(roleId);
        List<Long> permIds = request.getPermIds() == null ? new ArrayList<>() : request.getPermIds();
        if (!permIds.isEmpty()) {
            Long count = permissionMapper.selectCount(new LambdaQueryWrapper<SysPermission>()
                    .in(SysPermission::getPermId, permIds));
            if (count == null || count != permIds.size()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "存在无效的权限编号");
            }
        }
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, roleId));
        for (Long permId : permIds) {
            rolePermissionMapper.insert(new SysRolePermission(roleId, permId));
        }
        for (Long userId : baseMapper.selectUserIdsByRoleId(roleId)) {
            SessionRegistry.invalidate(userId);
        }
    }

    @Override
    public SysRole getByCode(String roleCode) {
        if (!StringUtils.hasText(roleCode)) {
            return null;
        }
        return baseMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode));
    }

    private SysRole requireRole(Long roleId) {
        SysRole role = baseMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "角色不存在");
        }
        return role;
    }

    private void apply(SysRole role, RoleSaveRequest request) {
        role.setRoleCode(request.getRoleCode().trim());
        role.setRoleName(request.getRoleName().trim());
        role.setDescription(request.getDescription());
        role.setSort(request.getSort() == null ? 0 : request.getSort());
        role.setStatus(request.getStatus() == null ? 1 : request.getStatus());
    }
}
