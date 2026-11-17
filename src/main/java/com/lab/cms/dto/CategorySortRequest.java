package com.lab.cms.dto;

import javax.validation.constraints.NotNull;

public class CategorySortRequest {
    @NotNull(message = "分类编号不能为空")
    private Long categoryId;

    @NotNull(message = "排序值不能为空")
    private Integer sort;

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public Integer getSort() { return sort; }
    public void setSort(Integer sort) { this.sort = sort; }
}
