package com.lab.cms.vo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardVO {
    private long articleTotal;
    private Map<String, Long> statusCounts = new LinkedHashMap<>();
    private List<CategoryCountVO> categoryCounts = new ArrayList<>();
    private List<LogVO> recentLogs = new ArrayList<>();

    public long getArticleTotal() { return articleTotal; }
    public void setArticleTotal(long articleTotal) { this.articleTotal = articleTotal; }
    public Map<String, Long> getStatusCounts() { return statusCounts; }
    public void setStatusCounts(Map<String, Long> statusCounts) { this.statusCounts = statusCounts; }
    public List<CategoryCountVO> getCategoryCounts() { return categoryCounts; }
    public void setCategoryCounts(List<CategoryCountVO> categoryCounts) { this.categoryCounts = categoryCounts; }
    public List<LogVO> getRecentLogs() { return recentLogs; }
    public void setRecentLogs(List<LogVO> recentLogs) { this.recentLogs = recentLogs; }
}
