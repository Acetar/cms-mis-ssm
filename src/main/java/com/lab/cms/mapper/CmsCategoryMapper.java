package com.lab.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.cms.entity.CmsCategory;
import com.lab.cms.vo.CategoryCountVO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface CmsCategoryMapper extends BaseMapper<CmsCategory> {
    List<CategoryCountVO> selectArticleCounts();
}
