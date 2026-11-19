package com.lab.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.dto.PasswordResetRequest;
import com.lab.cms.dto.UserCreateRequest;
import com.lab.cms.dto.UserQueryDTO;
import com.lab.cms.dto.UserRoleRequest;
import com.lab.cms.dto.UserStatusRequest;
import com.lab.cms.dto.UserUpdateRequest;
import com.lab.cms.entity.CmsArticle;
import com.lab.cms.entity.SysRole;
import com.lab.cms.entity.SysUser;
import com.lab.cms.entity.SysUserRole;
import com.lab.cms.mapper.CmsArticleMapper;
import com.lab.cms.mapper.SysRoleMapper;
import com.lab.cms.mapper.SysUserMapper;
import com.lab.cms.mapper.SysUserRoleMapper;
import com.lab.cms.security.PasswordService;
import com.lab.cms.security.SessionRegistry;
import com.lab.cms.service.UserService;
import com.lab.cms.common.PageResult;
import com.lab.cms.vo.RoleVO;
import com.lab.cms.vo.UserRoleVO;
import com.lab.cms.vo.UserVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements UserService {
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final CmsArticleMapper articleMapper;
    private final PasswordService passwordService;

    public UserServiceImpl(SysRoleMapper roleMapper, SysUserRoleMapper userRoleMapper,
                           CmsArticleMapper articleMapper, PasswordService passwordService) {
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.articleMapper = articleMapper;
        this.passwordService = passwordService;
    }

    @Override
    public PageResult<UserVO> pageQuery(UserQueryDTO query) {
        int pageNo = query.getPage() == null ? 1 : query.getPage();
        int size = query.getSize() == null ? 10 : query.getSize();
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getNickname, keyword));
        }
        if (query.getStatus() != null) {
            wrapper.eq(SysUser::getStatus, query.getStatus());
        }
        if (query.getRoleId() != null) {
            List<Long> userIds = roleMapper.selectUserIdsByRoleId(query.getRoleId());
            if (userIds.isEmpty()) {
                return emptyPage(pageNo, size);
            }
            wrapper.in(SysUser::getUserId, userIds);
        }
        wrapper.orderByDesc(SysUser::getUserId);
        Page<SysUser> page = baseMapper.selectPage(new Page<>(pageNo, size), wrapper);
        Map<Long, List<RoleVO>> roles = rolesByUserIds(page.getRecords());
        return PageResult.from(page, user -> toVO(user, roles.getOrDefault(user.getUserId(), new ArrayList<>())));
    }

    @Override
    public UserVO detail(Long userId) {
        SysUser user = requireUser(userId);
        Map<Long, List<RoleVO>> roles = rolesByUserIds(Collections.singletonList(user));
        return toVO(user, roles.getOrDefault(userId, new ArrayList<>()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO create(UserCreateRequest request) {
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername().trim()));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(request.getUsername().trim());
        user.setPassword(passwordService.encode(request.getPassword()));
        user.setNickname(request.getNickname().trim());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        baseMapper.insert(user);
        if (request.getRoleIds() != null && !request.getRoleIds().isEmpty()) {
            replaceRoles(user.getUserId(), request.getRoleIds());
        }
        return detail(user.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO update(Long userId, UserUpdateRequest request) {
        SysUser user = requireUser(userId);
        user.setNickname(request.getNickname().trim());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }
        baseMapper.updateById(user);
        if (request.getStatus() != null && request.getStatus() == 0) {
            SessionRegistry.invalidate(userId);
        }
        return detail(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long userId, UserStatusRequest request) {
        SysUser user = requireUser(userId);
        user.setStatus(request.getStatus());
        baseMapper.updateById(user);
        if (request.getStatus() == 0) {
            SessionRegistry.invalidate(userId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(Long userId, UserRoleRequest request) {
        requireUser(userId);
        replaceRoles(userId, request.getRoleIds() == null ? new ArrayList<>() : request.getRoleIds());
        SessionRegistry.invalidate(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long userId, PasswordResetRequest request) {
        SysUser user = requireUser(userId);
        user.setPassword(passwordService.encode(request.getNewPassword()));
        baseMapper.updateById(user);
        SessionRegistry.invalidate(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long userId, Long currentUserId) {
        if (userId.equals(currentUserId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "不能删除自己");
        }
        SysUser user = requireUser(userId);
        Long articleCount = articleMapper.selectCount(new LambdaQueryWrapper<CmsArticle>()
                .eq(CmsArticle::getAuthorId, userId));
        if (articleCount != null && articleCount > 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "该用户存在文章，无法删除");
        }
        user.setUsername(user.getUsername() + "#deleted#" + userId);
        baseMapper.updateById(user);
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, userId));
        baseMapper.deleteById(userId);
        SessionRegistry.invalidate(userId);
    }

    @Override
    public List<UserVO> listAll() {
        List<SysUser> users = baseMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .orderByAsc(SysUser::getUserId));
        Map<Long, List<RoleVO>> roles = rolesByUserIds(users);
        return users.stream()
                .map(user -> toVO(user, roles.getOrDefault(user.getUserId(), new ArrayList<>())))
                .collect(Collectors.toList());
    }

    private void replaceRoles(Long userId, List<Long> roleIds) {
        List<Long> distinct = roleIds.stream().filter(java.util.Objects::nonNull).distinct()
                .collect(Collectors.toList());
        if (!distinct.isEmpty()) {
            Long count = roleMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                    .in(SysRole::getRoleId, distinct));
            if (count == null || count != distinct.size()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "存在无效的角色编号");
            }
        }
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, userId));
        for (Long roleId : distinct) {
            userRoleMapper.insert(new SysUserRole(userId, roleId));
        }
    }

    private Map<Long, List<RoleVO>> rolesByUserIds(List<SysUser> users) {
        if (users == null || users.isEmpty()) {
            return new HashMap<>();
        }
        List<Long> ids = users.stream().map(SysUser::getUserId).collect(Collectors.toList());
        List<UserRoleVO> rows = roleMapper.selectRolesByUserIds(ids);
        Map<Long, List<RoleVO>> map = new HashMap<>();
        for (UserRoleVO row : rows) {
            RoleVO role = new RoleVO();
            role.setRoleId(row.getRoleId());
            role.setRoleCode(row.getRoleCode());
            role.setRoleName(row.getRoleName());
            map.computeIfAbsent(row.getUserId(), key -> new ArrayList<>()).add(role);
        }
        return map;
    }

    private UserVO toVO(SysUser user, List<RoleVO> roles) {
        UserVO vo = UserVO.from(user);
        vo.setRoles(roles);
        return vo;
    }

    private SysUser requireUser(Long userId) {
        SysUser user = baseMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }
        return user;
    }

    private PageResult<UserVO> emptyPage(int pageNo, int size) {
        PageResult<UserVO> result = new PageResult<>();
        result.setCurrent(pageNo);
        result.setSize(size);
        result.setTotal(0);
        result.setPages(0);
        result.setRecords(new ArrayList<>());
        return result;
    }
}
