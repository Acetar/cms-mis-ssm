package com.lab.cms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.cms.dto.PasswordResetRequest;
import com.lab.cms.dto.UserCreateRequest;
import com.lab.cms.dto.UserQueryDTO;
import com.lab.cms.dto.UserRoleRequest;
import com.lab.cms.dto.UserStatusRequest;
import com.lab.cms.dto.UserUpdateRequest;
import com.lab.cms.entity.SysUser;
import com.lab.cms.common.PageResult;
import com.lab.cms.vo.UserVO;

import java.util.List;

public interface UserService extends IService<SysUser> {
    PageResult<UserVO> pageQuery(UserQueryDTO query);

    UserVO detail(Long userId);

    UserVO create(UserCreateRequest request);

    UserVO update(Long userId, UserUpdateRequest request);

    void updateStatus(Long userId, UserStatusRequest request);

    void assignRoles(Long userId, UserRoleRequest request);

    void resetPassword(Long userId, PasswordResetRequest request);

    void deleteUser(Long userId, Long currentUserId);

    List<UserVO> listAll();
}
