package com.lab.cms.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

public class ArticleSaveRequest {
    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过 200 个字符")
    private String title;

    @Size(max = 500, message = "摘要不能超过 500 个字符")
    private String summary;

    @NotBlank(message = "正文不能为空")
    private String content;

    @Size(max = 500, message = "封面地址不能超过 500 个字符")
    private String coverImage;

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    @Min(value = 0, message = "置顶只能为 0 或 1")
    @Max(value = 1, message = "置顶只能为 0 或 1")
    private Integer isTop = 0;

    @Min(value = 0, message = "推荐只能为 0 或 1")
    @Max(value = 1, message = "推荐只能为 0 或 1")
    private Integer isRecommend = 0;

    private Integer sort = 0;

    /** 更新时必填，用于乐观锁；新增时忽略。 */
    private Integer version;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getCoverImage() { return coverImage; }
    public void setCoverImage(String coverImage) { this.coverImage = coverImage; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public Integer getIsTop() { return isTop; }
    public void setIsTop(Integer isTop) { this.isTop = isTop; }
    public Integer getIsRecommend() { return isRecommend; }
    public void setIsRecommend(Integer isRecommend) { this.isRecommend = isRecommend; }
    public Integer getSort() { return sort; }
    public void setSort(Integer sort) { this.sort = sort; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
}
