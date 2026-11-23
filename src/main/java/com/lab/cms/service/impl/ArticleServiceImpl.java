package com.lab.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.cms.common.ArticleStatus;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.common.RoleConstants;
import com.lab.cms.dto.ArticleQueryDTO;
import com.lab.cms.dto.ArticleSaveRequest;
import com.lab.cms.dto.AuditRequest;
import com.lab.cms.dto.BatchIdsRequest;
import com.lab.cms.dto.VersionRequest;
import com.lab.cms.entity.CmsArticle;
import com.lab.cms.entity.CmsCategory;
import com.lab.cms.entity.SysUser;
import com.lab.cms.mapper.CmsArticleMapper;
import com.lab.cms.mapper.SysUserMapper;
import com.lab.cms.security.LoginUser;
import com.lab.cms.service.ArticleService;
import com.lab.cms.service.CategoryService;
import com.lab.cms.vo.ArticleDetailVO;
import com.lab.cms.vo.ArticleListItemVO;
import com.lab.cms.common.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ArticleServiceImpl extends ServiceImpl<CmsArticleMapper, CmsArticle>
        implements ArticleService {
    private final CategoryService categoryService;
    private final SysUserMapper userMapper;

    public ArticleServiceImpl(CategoryService categoryService, SysUserMapper userMapper) {
        this.categoryService = categoryService;
        this.userMapper = userMapper;
    }

    @Override
    public PageResult<ArticleListItemVO> pageQuery(ArticleQueryDTO query, LoginUser user) {
        int pageNo = query.getPage() == null ? 1 : query.getPage();
        int size = query.getSize() == null ? 10 : query.getSize();
        if (pageNo < 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "页码必须从 1 开始");
        }
        if (size < 1 || size > 100) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "每页条数必须在 1 到 100 之间");
        }

        List<Long> categoryIds = null;
        if (query.getCategoryId() != null) {
            if (Boolean.FALSE.equals(query.getIncludeChildren())) {
                categoryIds = Collections.singletonList(query.getCategoryId());
            } else {
                categoryIds = categoryService.descendantIds(query.getCategoryId());
            }
        }

        Long authorId = query.getAuthorId();
        if (isAuthorOnly(user)) {
            authorId = user.getUserId();
        }

        String orderBy = buildOrderBy(query.getSortBy(), query.getSortOrder());
        Page<ArticleListItemVO> page = new Page<>(pageNo, size);
        IPage<ArticleListItemVO> result = baseMapper.selectArticlePage(
                page, query, categoryIds, authorId, orderBy);
        return PageResult.from(result, item -> item);
    }

    @Override
    public ArticleDetailVO detail(Long articleId, LoginUser user) {
        CmsArticle article = requireArticle(articleId);
        requireViewable(article, user);
        return toDetail(article, user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ArticleDetailVO create(ArticleSaveRequest request, LoginUser user) {
        CmsCategory category = categoryService.requireEnabled(request.getCategoryId());
        CmsArticle article = new CmsArticle();
        apply(article, request);
        article.setAuthorId(user.getUserId());
        article.setStatus(ArticleStatus.DRAFT.getCode());
        article.setViewCount(0);
        article.setVersion(0);
        baseMapper.insert(article);
        return toDetail(article, user, category.getCategoryName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ArticleDetailVO update(Long articleId, ArticleSaveRequest request, LoginUser user) {
        CmsArticle article = requireArticle(articleId);
        requireEditable(article, user);
        if (article.getStatus() == ArticleStatus.PENDING.getCode()) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "待审核文章不可编辑");
        }
        if (request.getVersion() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "版本号不能为空");
        }
        CmsCategory category = categoryService.requireEnabled(request.getCategoryId());
        apply(article, request);
        article.setVersion(request.getVersion());
        if (baseMapper.updateById(article) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "文章已被他人修改，请刷新后重试");
        }
        return toDetail(requireArticle(articleId), user, category.getCategoryName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long articleId, LoginUser user) {
        CmsArticle article = requireArticle(articleId);
        requireEditable(article, user);
        if (article.getStatus() != ArticleStatus.DRAFT.getCode()
                && article.getStatus() != ArticleStatus.REJECTED.getCode()) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "当前状态不能提交审核");
        }
        article.setStatus(ArticleStatus.PENDING.getCode());
        article.setAuditRemark(null);
        if (baseMapper.updateById(article) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "文章已被他人修改，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ArticleDetailVO audit(Long articleId, AuditRequest request, LoginUser user) {
        CmsArticle article = requireArticle(articleId);
        if (article.getStatus() != ArticleStatus.PENDING.getCode()) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "只有待审核文章可以审核");
        }
        if (Boolean.FALSE.equals(request.getApproved()) && !StringUtils.hasText(request.getRemark())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "驳回时必须填写审核意见");
        }
        article.setStatus(Boolean.TRUE.equals(request.getApproved())
                ? ArticleStatus.PUBLISHED.getCode() : ArticleStatus.REJECTED.getCode());
        article.setAuditUserId(user.getUserId());
        article.setAuditTime(LocalDateTime.now());
        article.setAuditRemark(request.getRemark());
        if (Boolean.TRUE.equals(request.getApproved())) {
            article.setPublishTime(LocalDateTime.now());
            article.setOfflineTime(null);
        } else {
            article.setPublishTime(null);
        }
        article.setVersion(request.getVersion());
        if (baseMapper.updateById(article) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "文章已被他人审核，请刷新后重试");
        }
        return toDetail(requireArticle(articleId), user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offline(Long articleId, VersionRequest request, LoginUser user) {
        CmsArticle article = requireArticle(articleId);
        if (article.getStatus() != ArticleStatus.PUBLISHED.getCode()) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "只有已发布文章可以下架");
        }
        article.setStatus(ArticleStatus.OFFLINE.getCode());
        article.setOfflineTime(LocalDateTime.now());
        article.setVersion(request.getVersion());
        if (baseMapper.updateById(article) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "文章已被他人修改，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchPublish(BatchIdsRequest request, LoginUser user) {
        List<CmsArticle> articles = loadBatch(request.getIds());
        for (CmsArticle article : articles) {
            if (article.getStatus() != ArticleStatus.PENDING.getCode()
                    && article.getStatus() != ArticleStatus.OFFLINE.getCode()) {
                throw new BusinessException(ErrorCode.CONFLICT.getCode(),
                        "文章《" + article.getTitle() + "》当前状态不能发布");
            }
        }
        LocalDateTime now = LocalDateTime.now();
        for (CmsArticle article : articles) {
            if (article.getStatus() == ArticleStatus.PENDING.getCode()) {
                article.setAuditUserId(user.getUserId());
                article.setAuditTime(now);
            }
            article.setStatus(ArticleStatus.PUBLISHED.getCode());
            article.setPublishTime(now);
            article.setOfflineTime(null);
            if (baseMapper.updateById(article) != 1) {
                throw new BusinessException(ErrorCode.CONFLICT.getCode(),
                        "文章《" + article.getTitle() + "》已被他人修改");
            }
        }
        return articles.size();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchOffline(BatchIdsRequest request, LoginUser user) {
        List<CmsArticle> articles = loadBatch(request.getIds());
        for (CmsArticle article : articles) {
            if (article.getStatus() != ArticleStatus.PUBLISHED.getCode()) {
                throw new BusinessException(ErrorCode.CONFLICT.getCode(),
                        "文章《" + article.getTitle() + "》不是已发布状态");
            }
        }
        LocalDateTime now = LocalDateTime.now();
        for (CmsArticle article : articles) {
            article.setStatus(ArticleStatus.OFFLINE.getCode());
            article.setOfflineTime(now);
            if (baseMapper.updateById(article) != 1) {
                throw new BusinessException(ErrorCode.CONFLICT.getCode(),
                        "文章《" + article.getTitle() + "》已被他人修改");
            }
        }
        return articles.size();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteArticle(Long articleId, LoginUser user) {
        CmsArticle article = requireArticle(articleId);
        requireDeletable(article, user);
        baseMapper.deleteById(articleId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(BatchIdsRequest request, LoginUser user) {
        List<CmsArticle> articles = loadBatch(request.getIds());
        for (CmsArticle article : articles) {
            requireDeletable(article, user);
        }
        baseMapper.deleteBatchIds(articles.stream().map(CmsArticle::getArticleId)
                .collect(Collectors.toList()));
        return articles.size();
    }

    private List<CmsArticle> loadBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "请选择至少一条记录");
        }
        if (ids.size() > 100) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "单次最多操作 100 条记录");
        }
        List<CmsArticle> articles = baseMapper.selectBatchIds(ids);
        if (articles.size() != ids.size()) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "部分文章不存在");
        }
        return articles;
    }

    private void requireViewable(CmsArticle article, LoginUser user) {
        if (isAdmin(user) || isEditor(user) || isAuditor(user)) {
            return;
        }
        if (isAuthorOnly(user) && Objects.equals(article.getAuthorId(), user.getUserId())) {
            return;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "只能查看本人文章");
    }

    private void requireEditable(CmsArticle article, LoginUser user) {
        if (isAdmin(user) || isEditor(user)) {
            return;
        }
        if (isAuthorOnly(user) && Objects.equals(article.getAuthorId(), user.getUserId())
                && article.getStatus() != ArticleStatus.PUBLISHED.getCode()
                && article.getStatus() != ArticleStatus.OFFLINE.getCode()) {
            return;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "只能编辑本人草稿或驳回文章");
    }

    private void requireDeletable(CmsArticle article, LoginUser user) {
        if (article.getStatus() == ArticleStatus.PENDING.getCode()) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "待审核文章不可删除");
        }
        if (isAdmin(user)) {
            return;
        }
        if (isEditor(user) && article.getStatus() != ArticleStatus.PUBLISHED.getCode()) {
            return;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "无权删除该文章");
    }

    private CmsArticle requireArticle(Long articleId) {
        CmsArticle article = baseMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "文章不存在");
        }
        return article;
    }

    private ArticleDetailVO toDetail(CmsArticle article, LoginUser user) {
        String categoryName = null;
        if (article.getCategoryId() != null) {
            CmsCategory category = categoryService.getById(article.getCategoryId());
            categoryName = category == null ? null : category.getCategoryName();
        }
        return toDetail(article, user, categoryName);
    }

    private ArticleDetailVO toDetail(CmsArticle article, LoginUser user, String categoryName) {
        ArticleDetailVO vo = new ArticleDetailVO();
        vo.setArticleId(article.getArticleId());
        vo.setTitle(article.getTitle());
        vo.setSummary(article.getSummary());
        vo.setContent(article.getContent());
        vo.setCoverImage(article.getCoverImage());
        vo.setCategoryId(article.getCategoryId());
        vo.setCategoryName(categoryName);
        vo.setAuthorId(article.getAuthorId());
        SysUser author = userMapper.selectById(article.getAuthorId());
        vo.setAuthorName(author == null ? null : author.getNickname());
        vo.setStatus(article.getStatus());
        vo.setAuditUserId(article.getAuditUserId());
        if (article.getAuditUserId() != null) {
            SysUser auditor = userMapper.selectById(article.getAuditUserId());
            vo.setAuditorName(auditor == null ? null : auditor.getNickname());
        }
        vo.setAuditTime(article.getAuditTime());
        vo.setAuditRemark(article.getAuditRemark());
        vo.setPublishTime(article.getPublishTime());
        vo.setOfflineTime(article.getOfflineTime());
        vo.setViewCount(article.getViewCount());
        vo.setIsTop(article.getIsTop());
        vo.setIsRecommend(article.getIsRecommend());
        vo.setSort(article.getSort());
        vo.setVersion(article.getVersion());
        vo.setCreateTime(article.getCreateTime());
        vo.setUpdateTime(article.getUpdateTime());

        boolean admin = isAdmin(user);
        boolean editor = isEditor(user);
        boolean auditor = isAuditor(user);
        boolean own = Objects.equals(article.getAuthorId(), user.getUserId());
        boolean pending = article.getStatus() == ArticleStatus.PENDING.getCode();
        boolean published = article.getStatus() == ArticleStatus.PUBLISHED.getCode();
        boolean offline = article.getStatus() == ArticleStatus.OFFLINE.getCode();

        vo.setCanEdit((admin || editor) ? !pending
                : (isAuthorOnly(user) && own && !published && !offline));
        vo.setCanAudit((admin || auditor) && pending);
        vo.setCanPublish((admin || auditor) && (pending || offline));
        vo.setCanDelete(!pending && (admin || (editor && !published)));
        return vo;
    }

    private void apply(CmsArticle article, ArticleSaveRequest request) {
        article.setTitle(request.getTitle().trim());
        article.setSummary(StringUtils.hasText(request.getSummary())
                ? request.getSummary().trim() : summarize(request.getContent()));
        article.setContent(request.getContent());
        article.setCoverImage(request.getCoverImage());
        article.setCategoryId(request.getCategoryId());
        article.setIsTop(request.getIsTop() == null ? 0 : request.getIsTop());
        article.setIsRecommend(request.getIsRecommend() == null ? 0 : request.getIsRecommend());
        article.setSort(request.getSort() == null ? 0 : request.getSort());
    }

    private String summarize(String content) {
        if (content == null) {
            return null;
        }
        String text = content.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
        return text.length() <= 120 ? text : text.substring(0, 120);
    }

    private String buildOrderBy(String sortBy, String sortOrder) {
        String direction = "asc".equalsIgnoreCase(sortOrder) ? "ASC" : "DESC";
        String field;
        if ("viewCount".equalsIgnoreCase(sortBy)) {
            field = "a.view_count";
        } else if ("createTime".equalsIgnoreCase(sortBy)) {
            field = "a.create_time";
        } else if ("sort".equalsIgnoreCase(sortBy)) {
            field = "a.sort";
        } else {
            field = "a.publish_time";
        }
        return "a.is_top DESC, " + field + " " + direction + ", a.article_id DESC";
    }

    private boolean isAdmin(LoginUser user) {
        return user.hasRole(RoleConstants.SUPER_ADMIN) || user.hasPermission("*:*:*");
    }

    private boolean isEditor(LoginUser user) {
        return user.hasRole(RoleConstants.EDITOR);
    }

    private boolean isAuditor(LoginUser user) {
        return user.hasRole(RoleConstants.AUDITOR);
    }

    private boolean isAuthorOnly(LoginUser user) {
        return user.hasRole(RoleConstants.AUTHOR)
                && !isAdmin(user) && !isEditor(user) && !isAuditor(user);
    }
}
