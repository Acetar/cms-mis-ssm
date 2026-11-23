package com.lab.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.cms.dto.ArticleQueryDTO;
import com.lab.cms.entity.CmsArticle;
import com.lab.cms.vo.ArticleListItemVO;
import com.lab.cms.vo.CategoryCountVO;
import com.lab.cms.vo.StatusCountVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CmsArticleMapper extends BaseMapper<CmsArticle> {
    IPage<ArticleListItemVO> selectArticlePage(Page<ArticleListItemVO> page,
                                              @Param("q") ArticleQueryDTO query,
                                              @Param("categoryIds") List<Long> categoryIds,
                                              @Param("authorId") Long authorId,
                                              @Param("orderBy") String orderBy);

    List<StatusCountVO> selectStatusCounts(@Param("authorId") Long authorId);

    List<CategoryCountVO> selectCategoryCounts(@Param("authorId") Long authorId);

    int increaseViewCount(@Param("articleId") Long articleId);
}
