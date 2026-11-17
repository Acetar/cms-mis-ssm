package com.lab.cms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.cms.dto.CategorySaveRequest;
import com.lab.cms.dto.CategorySortRequest;
import com.lab.cms.dto.CategoryStatusRequest;
import com.lab.cms.entity.CmsCategory;
import com.lab.cms.vo.CategoryTreeVO;

import java.util.List;

public interface CategoryService extends IService<CmsCategory> {
    List<CategoryTreeVO> tree(boolean onlyEnabled, boolean withArticleCount);

    CategoryTreeVO detail(Long categoryId);

    CategoryTreeVO create(CategorySaveRequest request);

    CategoryTreeVO update(Long categoryId, CategorySaveRequest request);

    void updateStatus(Long categoryId, CategoryStatusRequest request);

    void deleteCategory(Long categoryId);

    void sort(List<CategorySortRequest> requests);

    List<Long> descendantIds(Long categoryId);

    CmsCategory requireEnabled(Long categoryId);
}
