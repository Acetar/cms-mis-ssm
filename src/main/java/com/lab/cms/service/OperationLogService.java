package com.lab.cms.service;

import com.lab.cms.entity.SysOperationLog;
import com.lab.cms.vo.LogVO;
import com.lab.cms.common.PageResult;

public interface OperationLogService {
    void save(SysOperationLog log);

    PageResult<LogVO> pageQuery(com.lab.cms.dto.LogQueryDTO query);

    LogVO detail(Long logId);
}
