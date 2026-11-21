package com.lab.cms.service;

import com.lab.cms.security.LoginUser;
import com.lab.cms.vo.DashboardVO;

public interface DashboardService {
    DashboardVO stats(LoginUser user);
}
