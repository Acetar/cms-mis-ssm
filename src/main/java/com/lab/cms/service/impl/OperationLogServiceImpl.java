package com.lab.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.dto.LogQueryDTO;
import com.lab.cms.entity.SysOperationLog;
import com.lab.cms.mapper.SysOperationLogMapper;
import com.lab.cms.service.OperationLogService;
import com.lab.cms.vo.LogVO;
import com.lab.cms.common.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class OperationLogServiceImpl implements OperationLogService {
    private final SysOperationLogMapper logMapper;

    public OperationLogServiceImpl(SysOperationLogMapper logMapper) {
        this.logMapper = logMapper;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void save(SysOperationLog log) {
        logMapper.insert(log);
    }

    @Override
    public PageResult<LogVO> pageQuery(LogQueryDTO query) {
        int pageNo = query.getPage() == null ? 1 : query.getPage();
        int size = query.getSize() == null ? 10 : query.getSize();
        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            wrapper.eq(SysOperationLog::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getModule())) {
            wrapper.eq(SysOperationLog::getModule, query.getModule());
        }
        if (query.getStatus() != null) {
            wrapper.eq(SysOperationLog::getStatus, query.getStatus());
        }
        if (query.getStartTime() != null) {
            wrapper.ge(SysOperationLog::getCreateTime, query.getStartTime());
        }
        if (query.getEndTime() != null) {
            wrapper.le(SysOperationLog::getCreateTime, query.getEndTime());
        }
        wrapper.orderByDesc(SysOperationLog::getCreateTime).orderByDesc(SysOperationLog::getLogId);
        Page<SysOperationLog> page = logMapper.selectPage(new Page<>(pageNo, size), wrapper);
        return PageResult.from(page, LogVO::from);
    }

    @Override
    public LogVO detail(Long logId) {
        SysOperationLog log = logMapper.selectById(logId);
        if (log == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "日志不存在");
        }
        return LogVO.from(log);
    }
}
