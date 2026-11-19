package com.lab.cms.controller;

import com.lab.cms.aspect.LogOperation;
import com.lab.cms.common.Result;
import com.lab.cms.dto.CategorySaveRequest;
import com.lab.cms.dto.CategorySortRequest;
import com.lab.cms.dto.CategoryStatusRequest;
import com.lab.cms.security.RequirePermission;
import com.lab.cms.service.CategoryService;
import com.lab.cms.vo.CategoryTreeVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/tree")
    @RequirePermission("cms:category:view")
    public Result<List<CategoryTreeVO>> tree(
            @RequestParam(defaultValue = "false") boolean onlyEnabled,
            @RequestParam(defaultValue = "true") boolean withArticleCount) {
        return Result.ok(categoryService.tree(onlyEnabled, withArticleCount));
    }

    @GetMapping("/{id}")
    @RequirePermission("cms:category:view")
    public Result<CategoryTreeVO> detail(@PathVariable Long id) {
        return Result.ok(categoryService.detail(id));
    }

    @PostMapping
    @RequirePermission("cms:category:create")
    @LogOperation(module = "分类管理", operation = "新增分类", permCode = "cms:category:create")
    public Result<CategoryTreeVO> create(@Valid @RequestBody CategorySaveRequest request) {
        return Result.ok(categoryService.create(request));
    }

    @PutMapping("/{id}")
    @RequirePermission("cms:category:update")
    @LogOperation(module = "分类管理", operation = "修改分类", permCode = "cms:category:update")
    public Result<CategoryTreeVO> update(@PathVariable Long id,
                                         @Valid @RequestBody CategorySaveRequest request) {
        return Result.ok(categoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("cms:category:delete")
    @LogOperation(module = "分类管理", operation = "删除分类", permCode = "cms:category:delete")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    @RequirePermission("cms:category:update")
    @LogOperation(module = "分类管理", operation = "启停分类", permCode = "cms:category:update")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody CategoryStatusRequest request) {
        categoryService.updateStatus(id, request);
        return Result.ok();
    }

    @PutMapping("/sort")
    @RequirePermission("cms:category:update")
    @LogOperation(module = "分类管理", operation = "分类排序", permCode = "cms:category:update")
    public Result<Void> sort(@RequestBody List<CategorySortRequest> requests) {
        categoryService.sort(requests);
        return Result.ok();
    }
}
