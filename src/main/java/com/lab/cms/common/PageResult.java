package com.lab.cms.common;

import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 对外分页结构，避免把 MyBatis-Plus 内部字段直接暴露给客户端。
 */
public class PageResult<T> {
    private long current;
    private long size;
    private long total;
    private long pages;
    private List<T> records = new ArrayList<>();

    public PageResult() {
    }

    public static <S, T> PageResult<T> from(IPage<S> source, Function<S, T> mapper) {
        PageResult<T> out = new PageResult<>();
        out.setCurrent(source.getCurrent());
        out.setSize(source.getSize());
        out.setTotal(source.getTotal());
        out.setPages(source.getPages());
        out.setRecords(source.getRecords().stream().map(mapper).collect(Collectors.toList()));
        return out;
    }

    public long getCurrent() {
        return current;
    }

    public void setCurrent(long current) {
        this.current = current;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public long getPages() {
        return pages;
    }

    public void setPages(long pages) {
        this.pages = pages;
    }

    public List<T> getRecords() {
        return records;
    }

    public void setRecords(List<T> records) {
        this.records = records;
    }
}
