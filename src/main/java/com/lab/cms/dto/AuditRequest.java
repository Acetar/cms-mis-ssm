package com.lab.cms.dto;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

public class AuditRequest {
    @NotNull(message = "审核结果不能为空")
    private Boolean approved;

    @Size(max = 500, message = "审核意见不能超过 500 个字符")
    private String remark;

    @NotNull(message = "版本号不能为空")
    private Integer version;

    public Boolean getApproved() { return approved; }
    public void setApproved(Boolean approved) { this.approved = approved; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
}
