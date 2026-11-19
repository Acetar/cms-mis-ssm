package com.lab.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.common.RoleConstants;
import com.lab.cms.dto.ChangePasswordRequest;
import com.lab.cms.dto.LoginRequest;
import com.lab.cms.dto.RegisterRequest;
import com.lab.cms.entity.SysRole;
import com.lab.cms.entity.SysUser;
import com.lab.cms.entity.SysUserRole;
import com.lab.cms.mapper.SysRoleMapper;
import com.lab.cms.mapper.SysUserMapper;
import com.lab.cms.mapper.SysUserRoleMapper;
import com.lab.cms.security.LoginUser;
import com.lab.cms.security.LoginUserHolder;
import com.lab.cms.security.PasswordService;
import com.lab.cms.security.SessionRegistry;
import com.lab.cms.service.AuthService;
import com.lab.cms.service.RoleService;
import com.lab.cms.vo.LoginUserVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final RoleService roleService;
    private final PasswordService passwordService;

    public AuthServiceImpl(SysUserMapper userMapper, SysRoleMapper roleMapper,
                           SysUserRoleMapper userRoleMapper, RoleService roleService,
                           PasswordService passwordService) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.roleService = roleService;
        this.passwordService = passwordService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginUserVO login(LoginRequest request, HttpServletRequest servletRequest) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername().trim()));
        if (user == null || !passwordService.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED.getCode(), "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED.getCode(), "账号已禁用，请联系管理员");
        }

        List<String> roles = roleMapper.selectRoleCodesByUserId(user.getUserId());
        List<String> permissions = roleMapper.selectPermissionCodesByUserId(user.getUserId());
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(user.getUserId());
        loginUser.setUsername(user.getUsername());
        loginUser.setNickname(user.getNickname());
        loginUser.setRoles(new HashSet<>(roles));
        loginUser.setPermissions(new HashSet<>(permissions));
        if (roles.contains(RoleConstants.SUPER_ADMIN)) {
            loginUser.getPermissions().add("*:*:*");
        }

        HttpSession existing = servletRequest.getSession(false);
        if (existing != null) {
            servletRequest.changeSessionId();
        }
        HttpSession session = servletRequest.getSession(true);
        session.setMaxInactiveInterval(30 * 60);
        session.setAttribute(LoginUser.SESSION_KEY, loginUser);
        session.setAttribute(LoginUser.USER_ID_KEY, loginUser.getUserId());
        SessionRegistry.register(loginUser.getUserId(), session);

        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getUserId, user.getUserId())
                .set(SysUser::getLastLoginTime, LocalDateTime.now())
                .set(SysUser::getLastLoginIp, clientIp(servletRequest)));
        return LoginUserVO.from(loginUser);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "两次输入的密码不一致");
        }
        Long count = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername().trim()));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "用户名已存在");
        }
        SysRole authorRole = roleService.getByCode(RoleConstants.AUTHOR);
        if (authorRole == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR.getCode(), "系统未初始化 AUTHOR 角色");
        }
        SysUser user = new SysUser();
        user.setUsername(request.getUsername().trim());
        user.setPassword(passwordService.encode(request.getPassword()));
        user.setNickname(request.getNickname().trim());
        user.setEmail(request.getEmail());
        user.setStatus(1);
        userMapper.insert(user);
        userRoleMapper.insert(new SysUserRole(user.getUserId(), authorRole.getRoleId()));
    }

    @Override
    public void logout(HttpServletRequest servletRequest) {
        HttpSession session = servletRequest.getSession(false);
        if (session != null) {
            SessionRegistry.remove(session);
            session.invalidate();
        }
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordRequest request) {
        LoginUser loginUser = LoginUserHolder.get();
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        SysUser user = userMapper.selectById(loginUser.getUserId());
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (!passwordService.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "原密码不正确");
        }
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "两次输入的新密码不一致");
        }
        user.setPassword(passwordService.encode(request.getNewPassword()));
        userMapper.updateById(user);
        SessionRegistry.invalidate(user.getUserId());
    }

    @Override
    public LoginUserVO current() {
        LoginUser user = LoginUserHolder.get();
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return LoginUserVO.from(user);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
