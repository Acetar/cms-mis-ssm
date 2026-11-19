package com.lab.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.dto.CategorySaveRequest;
import com.lab.cms.dto.CategorySortRequest;
import com.lab.cms.dto.CategoryStatusRequest;
import com.lab.cms.entity.CmsArticle;
import com.lab.cms.entity.CmsCategory;
import com.lab.cms.mapper.CmsArticleMapper;
import com.lab.cms.mapper.CmsCategoryMapper;
import com.lab.cms.service.CategoryService;
import com.lab.cms.vo.CategoryCountVO;
import com.lab.cms.vo.CategoryTreeVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class CategoryServiceImpl extends ServiceImpl<CmsCategoryMapper, CmsCategory>
        implements CategoryService {
    private final CmsArticleMapper articleMapper;

    public CategoryServiceImpl(CmsArticleMapper articleMapper) {
        this.articleMapper = articleMapper;
    }

    @Override
    public List<CategoryTreeVO> tree(boolean onlyEnabled, boolean withArticleCount) {
        LambdaQueryWrapper<CmsCategory> wrapper = new LambdaQueryWrapper<>();
        if (onlyEnabled) {
            wrapper.eq(CmsCategory::getStatus, 1);
        }
        wrapper.orderByAsc(CmsCategory::getSort).orderByAsc(CmsCategory::getCategoryId);
        List<CmsCategory> all = baseMapper.selectList(wrapper);
        Map<Long, CategoryTreeVO> map = new LinkedHashMap<>();
        for (CmsCategory category : all) {
            map.put(category.getCategoryId(), toVO(category));
        }
        List<CategoryTreeVO> roots = new ArrayList<>();
        for (CategoryTreeVO node : map.values()) {
            CategoryTreeVO parent = node.getParentId() == null ? null : map.get(node.getParentId());
            if (parent == null) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        if (withArticleCount) {
            Map<Long, Integer> counts = new HashMap<>();
            for (CategoryCountVO count : baseMapper.selectArticleCounts()) {
                counts.put(count.getCategoryId(), count.getCount() == null ? 0 : count.getCount().intValue());
            }
            for (CategoryTreeVO node : map.values()) {
                node.setArticleCount(counts.getOrDefault(node.getCategoryId(), 0));
            }
        }
        return roots;
    }

    @Override
    public CategoryTreeVO detail(Long categoryId) {
        CmsCategory category = requireCategory(categoryId);
        CategoryTreeVO vo = toVO(category);
        Long count = articleMapper.selectCount(new LambdaQueryWrapper<CmsArticle>()
                .eq(CmsArticle::getCategoryId, categoryId));
        vo.setArticleCount(count == null ? 0 : count.intValue());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryTreeVO create(CategorySaveRequest request) {
        CmsCategory category = new CmsCategory();
        apply(category, request);
        int level = 1;
        if (request.getParentId() != null) {
            CmsCategory parent = requireCategory(request.getParentId());
            if (parent.getLevel() >= 3) {
                throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "分类最多支持 3 级");
            }
            level = parent.getLevel() + 1;
        }
        category.setLevel(level);
        checkUnique(category, null);
        baseMapper.insert(category);
        return detail(category.getCategoryId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryTreeVO update(Long categoryId, CategorySaveRequest request) {
        CmsCategory category = requireCategory(categoryId);
        Long oldParentId = category.getParentId();
        if (request.getParentId() != null) {
            if (request.getParentId().equals(categoryId)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "不能把分类移动到自身");
            }
            if (descendantIds(categoryId).contains(request.getParentId())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "不能把分类移动到自己的子分类");
            }
        }
        apply(category, request);
        int level = 1;
        if (request.getParentId() != null) {
            CmsCategory parent = requireCategory(request.getParentId());
            if (parent.getLevel() >= 3) {
                throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "分类最多支持 3 级");
            }
            level = parent.getLevel() + 1;
        }
        category.setLevel(level);
        checkUnique(category, categoryId);
        baseMapper.updateById(category);
        if (!java.util.Objects.equals(oldParentId, category.getParentId())) {
            updateDescendantLevels(categoryId, level);
        }
        return detail(categoryId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long categoryId, CategoryStatusRequest request) {
        CmsCategory category = requireCategory(categoryId);
        category.setStatus(request.getStatus());
        baseMapper.updateById(category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long categoryId) {
        CmsCategory category = requireCategory(categoryId);
        Long children = baseMapper.selectCount(new LambdaQueryWrapper<CmsCategory>()
                .eq(CmsCategory::getParentId, categoryId));
        if (children != null && children > 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "该分类下存在子分类，无法删除");
        }
        Long articles = articleMapper.selectCount(new LambdaQueryWrapper<CmsArticle>()
                .eq(CmsArticle::getCategoryId, categoryId));
        if (articles != null && articles > 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "该分类下存在文章，无法删除");
        }
        category.setCategoryCode(category.getCategoryCode() + "#deleted#" + categoryId);
        category.setCategoryName(category.getCategoryName() + "#deleted#" + categoryId);
        baseMapper.updateById(category);
        baseMapper.deleteById(categoryId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sort(List<CategorySortRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "排序列表不能为空");
        }
        if (requests.size() > 100) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "单次最多排序 100 条");
        }
        for (CategorySortRequest request : requests) {
            CmsCategory category = requireCategory(request.getCategoryId());
            category.setSort(request.getSort());
            baseMapper.updateById(category);
        }
    }

    @Override
    public List<Long> descendantIds(Long categoryId) {
        List<CmsCategory> all = baseMapper.selectList(new LambdaQueryWrapper<>());
        Map<Long, List<Long>> children = new HashMap<>();
        for (CmsCategory category : all) {
            if (category.getParentId() != null) {
                children.computeIfAbsent(category.getParentId(), key -> new ArrayList<>())
                        .add(category.getCategoryId());
            }
        }
        List<Long> result = new ArrayList<>();
        collect(categoryId, children, result, new HashSet<>());
        return result;
    }

    @Override
    public CmsCategory requireEnabled(Long categoryId) {
        CmsCategory category = requireCategory(categoryId);
        if (category.getStatus() == null || category.getStatus() != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "请选择启用状态的分类");
        }
        return category;
    }

    private void collect(Long id, Map<Long, List<Long>> children, List<Long> result, Set<Long> visited) {
        if (id == null || !visited.add(id)) {
            return;
        }
        result.add(id);
        for (Long child : children.getOrDefault(id, new ArrayList<>())) {
            collect(child, children, result, visited);
        }
    }

    private void updateDescendantLevels(Long parentId, int parentLevel) {
        List<CmsCategory> all = baseMapper.selectList(new LambdaQueryWrapper<>());
        Map<Long, List<CmsCategory>> children = new HashMap<>();
        for (CmsCategory category : all) {
            if (category.getParentId() != null) {
                children.computeIfAbsent(category.getParentId(), key -> new ArrayList<>()).add(category);
            }
        }
        updateLevels(children, parentId, parentLevel);
    }

    private void updateLevels(Map<Long, List<CmsCategory>> children, Long parentId, int parentLevel) {
        for (CmsCategory child : children.getOrDefault(parentId, new ArrayList<>())) {
            int level = parentLevel + 1;
            if (level > 3) {
                throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "分类最多支持 3 级");
            }
            child.setLevel(level);
            baseMapper.updateById(child);
            updateLevels(children, child.getCategoryId(), level);
        }
    }

    private void checkUnique(CmsCategory category, Long excludeId) {
        LambdaQueryWrapper<CmsCategory> codeQuery = new LambdaQueryWrapper<CmsCategory>()
                .eq(CmsCategory::getCategoryCode, category.getCategoryCode());
        if (excludeId != null) {
            codeQuery.ne(CmsCategory::getCategoryId, excludeId);
        }
        Long codeCount = baseMapper.selectCount(codeQuery);
        if (codeCount != null && codeCount > 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "分类编码已存在");
        }

        LambdaQueryWrapper<CmsCategory> nameQuery = new LambdaQueryWrapper<CmsCategory>()
                .eq(CmsCategory::getCategoryName, category.getCategoryName());
        if (category.getParentId() == null) {
            nameQuery.isNull(CmsCategory::getParentId);
        } else {
            nameQuery.eq(CmsCategory::getParentId, category.getParentId());
        }
        if (excludeId != null) {
            nameQuery.ne(CmsCategory::getCategoryId, excludeId);
        }
        Long nameCount = baseMapper.selectCount(nameQuery);
        if (nameCount != null && nameCount > 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "同级分类名称已存在");
        }
    }

    private void apply(CmsCategory category, CategorySaveRequest request) {
        category.setParentId(request.getParentId());
        category.setCategoryName(request.getCategoryName().trim());
        category.setCategoryCode(request.getCategoryCode().trim());
        category.setDescription(request.getDescription());
        category.setSort(request.getSort() == null ? 0 : request.getSort());
        category.setStatus(request.getStatus() == null ? 1 : request.getStatus());
    }

    private CmsCategory requireCategory(Long categoryId) {
        if (categoryId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "分类编号不能为空");
        }
        CmsCategory category = baseMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "分类不存在");
        }
        return category;
    }

    private CategoryTreeVO toVO(CmsCategory category) {
        CategoryTreeVO vo = new CategoryTreeVO();
        vo.setCategoryId(category.getCategoryId());
        vo.setParentId(category.getParentId());
        vo.setCategoryName(category.getCategoryName());
        vo.setCategoryCode(category.getCategoryCode());
        vo.setDescription(category.getDescription());
        vo.setLevel(category.getLevel());
        vo.setSort(category.getSort());
        vo.setStatus(category.getStatus());
        return vo;
    }
}
