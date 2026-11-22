package com.lab.cms.controller;

import com.lab.cms.aspect.LogOperation;
import com.lab.cms.common.Result;
import com.lab.cms.dto.ArticleQueryDTO;
import com.lab.cms.dto.ArticleSaveRequest;
import com.lab.cms.dto.AuditRequest;
import com.lab.cms.dto.BatchIdsRequest;
import com.lab.cms.dto.VersionRequest;
import com.lab.cms.security.LoginUserHolder;
import com.lab.cms.security.RequirePermission;
import com.lab.cms.service.ArticleService;
import com.lab.cms.vo.ArticleDetailVO;
import com.lab.cms.vo.ArticleListItemVO;
import com.lab.cms.common.PageResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/articles")
public class ArticleController {
    private final ArticleService articleService;

    public ArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    @GetMapping
    @RequirePermission("cms:article:view")
    public Result<PageResult<ArticleListItemVO>> page(@Valid ArticleQueryDTO query) {
        return Result.ok(articleService.pageQuery(query, LoginUserHolder.get()));
    }

    @GetMapping("/{id}")
    @RequirePermission("cms:article:view")
    public Result<ArticleDetailVO> detail(@PathVariable Long id) {
        return Result.ok(articleService.detail(id, LoginUserHolder.get()));
    }

    @PostMapping
    @RequirePermission("cms:article:create")
    @LogOperation(module = "文章管理", operation = "新增文章", permCode = "cms:article:create")
    public Result<ArticleDetailVO> create(@Valid @RequestBody ArticleSaveRequest request) {
        return Result.ok(articleService.create(request, LoginUserHolder.get()));
    }

    @PutMapping("/{id}")
    @RequirePermission("cms:article:update")
    @LogOperation(module = "文章管理", operation = "修改文章", permCode = "cms:article:update")
    public Result<ArticleDetailVO> update(@PathVariable Long id,
                                          @Valid @RequestBody ArticleSaveRequest request) {
        return Result.ok(articleService.update(id, request, LoginUserHolder.get()));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("cms:article:delete")
    @LogOperation(module = "文章管理", operation = "删除文章", permCode = "cms:article:delete")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.deleteArticle(id, LoginUserHolder.get());
        return Result.ok();
    }

    @DeleteMapping
    @RequirePermission("cms:article:delete")
    @LogOperation(module = "文章管理", operation = "批量删除文章", permCode = "cms:article:delete")
    public Result<Integer> batchDelete(@Valid @RequestBody BatchIdsRequest request) {
        return Result.ok(articleService.batchDelete(request, LoginUserHolder.get()));
    }

    @PutMapping("/{id}/submit")
    @RequirePermission("cms:article:update")
    @LogOperation(module = "文章管理", operation = "提交审核", permCode = "cms:article:update")
    public Result<Void> submit(@PathVariable Long id) {
        articleService.submit(id, LoginUserHolder.get());
        return Result.ok();
    }

    @PutMapping("/{id}/audit")
    @RequirePermission("cms:article:audit")
    @LogOperation(module = "文章管理", operation = "审核文章", permCode = "cms:article:audit")
    public Result<ArticleDetailVO> audit(@PathVariable Long id,
                                         @Valid @RequestBody AuditRequest request) {
        return Result.ok(articleService.audit(id, request, LoginUserHolder.get()));
    }

    @PutMapping("/{id}/offline")
    @RequirePermission("cms:article:publish")
    @LogOperation(module = "文章管理", operation = "下架文章", permCode = "cms:article:publish")
    public Result<Void> offline(@PathVariable Long id,
                                @Valid @RequestBody VersionRequest request) {
        articleService.offline(id, request, LoginUserHolder.get());
        return Result.ok();
    }

    @PutMapping("/batch/publish")
    @RequirePermission("cms:article:publish")
    @LogOperation(module = "文章管理", operation = "批量发布", permCode = "cms:article:publish")
    public Result<Integer> batchPublish(@Valid @RequestBody BatchIdsRequest request) {
        return Result.ok(articleService.batchPublish(request, LoginUserHolder.get()));
    }

    @PutMapping("/batch/offline")
    @RequirePermission("cms:article:publish")
    @LogOperation(module = "文章管理", operation = "批量下架", permCode = "cms:article:publish")
    public Result<Integer> batchOffline(@Valid @RequestBody BatchIdsRequest request) {
        return Result.ok(articleService.batchOffline(request, LoginUserHolder.get()));
    }
}
