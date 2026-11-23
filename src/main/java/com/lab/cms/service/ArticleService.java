package com.lab.cms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.cms.dto.ArticleQueryDTO;
import com.lab.cms.dto.ArticleSaveRequest;
import com.lab.cms.dto.AuditRequest;
import com.lab.cms.dto.BatchIdsRequest;
import com.lab.cms.dto.VersionRequest;
import com.lab.cms.entity.CmsArticle;
import com.lab.cms.security.LoginUser;
import com.lab.cms.vo.ArticleDetailVO;
import com.lab.cms.vo.ArticleListItemVO;
import com.lab.cms.common.PageResult;

public interface ArticleService extends IService<CmsArticle> {
    PageResult<ArticleListItemVO> pageQuery(ArticleQueryDTO query, LoginUser user);

    ArticleDetailVO detail(Long articleId, LoginUser user);

    ArticleDetailVO create(ArticleSaveRequest request, LoginUser user);

    ArticleDetailVO update(Long articleId, ArticleSaveRequest request, LoginUser user);

    void submit(Long articleId, LoginUser user);

    ArticleDetailVO audit(Long articleId, AuditRequest request, LoginUser user);

    void offline(Long articleId, VersionRequest request, LoginUser user);

    int batchPublish(BatchIdsRequest request, LoginUser user);

    int batchOffline(BatchIdsRequest request, LoginUser user);

    void deleteArticle(Long articleId, LoginUser user);

    int batchDelete(BatchIdsRequest request, LoginUser user);
}
