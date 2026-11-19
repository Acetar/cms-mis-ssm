package com.lab.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.cms.entity.SysPermission;
import com.lab.cms.mapper.SysPermissionMapper;
import com.lab.cms.service.PermissionService;
import com.lab.cms.vo.PermissionTreeVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PermissionServiceImpl implements PermissionService {
    private final SysPermissionMapper permissionMapper;

    public PermissionServiceImpl(SysPermissionMapper permissionMapper) {
        this.permissionMapper = permissionMapper;
    }

    @Override
    public List<PermissionTreeVO> tree() {
        List<SysPermission> all = permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .orderByAsc(SysPermission::getParentId)
                .orderByAsc(SysPermission::getSort)
                .orderByAsc(SysPermission::getPermId));
        Map<Long, PermissionTreeVO> map = new LinkedHashMap<>();
        for (SysPermission permission : all) {
            map.put(permission.getPermId(), PermissionTreeVO.from(permission));
        }
        List<PermissionTreeVO> roots = new ArrayList<>();
        for (PermissionTreeVO node : map.values()) {
            PermissionTreeVO parent = node.getParentId() == null ? null : map.get(node.getParentId());
            if (parent == null) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        return roots;
    }
}
