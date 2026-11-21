package com.lab.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.cms.common.ArticleStatus;
import com.lab.cms.common.RoleConstants;
import com.lab.cms.entity.SysOperationLog;
import com.lab.cms.mapper.CmsArticleMapper;
import com.lab.cms.mapper.SysOperationLogMapper;
import com.lab.cms.security.LoginUser;
import com.lab.cms.service.DashboardService;
import com.lab.cms.vo.DashboardVO;
import com.lab.cms.vo.LogVO;
import com.lab.cms.vo.StatusCountVO;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardServiceImpl implements DashboardService {
    private final CmsArticleMapper articleMapper;
    private final SysOperationLogMapper logMapper;

    public DashboardServiceImpl(CmsArticleMapper articleMapper, SysOperationLogMapper logMapper) {
        this.articleMapper = articleMapper;
        this.logMapper = logMapper;
    }

    @Override
    public DashboardVO stats(LoginUser user) {
        Long authorId = isAuthorOnly(user) ? user.getUserId() : null;
        List<StatusCountVO> rows = articleMapper.selectStatusCounts(authorId);
        Map<String, Long> counts = new LinkedHashMap<>();
        for (ArticleStatus status : ArticleStatus.values()) {
            counts.put(status.name().toLowerCase(), 0L);
        }
        long total = 0L;
        for (StatusCountVO row : rows) {
            String key = ArticleStatus.valueOf(statusName(row.getStatus())).name().toLowerCase();
            long value = row.getCount() == null ? 0L : row.getCount();
            counts.put(key, value);
            total += value;
        }

        DashboardVO vo = new DashboardVO();
        vo.setArticleTotal(total);
        vo.setStatusCounts(counts);
        vo.setCategoryCounts(articleMapper.selectCategoryCounts(authorId));

        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<>();
        if (authorId != null) {
            wrapper.eq(SysOperationLog::getUserId, authorId);
        }
        wrapper.orderByDesc(SysOperationLog::getCreateTime).orderByDesc(SysOperationLog::getLogId)
                .last("LIMIT 10");
        List<SysOperationLog> logs = logMapper.selectList(wrapper);
        vo.setRecentLogs(logs.stream().map(LogVO::from).collect(Collectors.toList()));
        return vo;
    }

    private String statusName(Integer status) {
        if (status == null) {
            return "DRAFT";
        }
        for (ArticleStatus value : ArticleStatus.values()) {
            if (value.getCode() == status) {
                return value.name();
            }
        }
        return "DRAFT";
    }

    private boolean isAuthorOnly(LoginUser user) {
        return user.hasRole(RoleConstants.AUTHOR)
                && !user.hasRole(RoleConstants.SUPER_ADMIN)
                && !user.hasRole(RoleConstants.EDITOR)
                && !user.hasRole(RoleConstants.AUDITOR);
    }
}
