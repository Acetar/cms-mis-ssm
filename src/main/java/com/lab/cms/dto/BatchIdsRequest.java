package com.lab.cms.dto;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.List;

public class BatchIdsRequest {
    @NotEmpty(message = "请选择至少一条记录")
    @Size(max = 100, message = "单次最多操作 100 条记录")
    private List<Long> ids;

    public List<Long> getIds() { return ids; }
    public void setIds(List<Long> ids) { this.ids = ids; }
}
