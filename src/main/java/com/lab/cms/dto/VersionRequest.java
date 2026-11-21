package com.lab.cms.dto;

import javax.validation.constraints.NotNull;

public class VersionRequest {
    @NotNull(message = "版本号不能为空")
    private Integer version;

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
}
