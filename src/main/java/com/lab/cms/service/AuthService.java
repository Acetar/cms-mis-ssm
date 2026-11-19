package com.lab.cms.service;

import com.lab.cms.dto.ChangePasswordRequest;
import com.lab.cms.dto.LoginRequest;
import com.lab.cms.dto.RegisterRequest;
import com.lab.cms.vo.LoginUserVO;

import javax.servlet.http.HttpServletRequest;

public interface AuthService {
    LoginUserVO login(LoginRequest request, HttpServletRequest servletRequest);

    void register(RegisterRequest request);

    void logout(HttpServletRequest servletRequest);

    void changePassword(ChangePasswordRequest request);

    LoginUserVO current();
}
