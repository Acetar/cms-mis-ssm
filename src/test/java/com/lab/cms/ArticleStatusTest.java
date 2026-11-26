package com.lab.cms;

import com.lab.cms.common.ArticleStatus;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ArticleStatusTest {
    @Test
    public void labelsAreStable() {
        assertEquals("草稿", ArticleStatus.labelOf(0));
        assertEquals("待审核", ArticleStatus.labelOf(1));
        assertEquals("已发布", ArticleStatus.labelOf(2));
        assertEquals("已驳回", ArticleStatus.labelOf(3));
        assertEquals("已下架", ArticleStatus.labelOf(4));
        assertEquals("未知", ArticleStatus.labelOf(99));
    }
}
