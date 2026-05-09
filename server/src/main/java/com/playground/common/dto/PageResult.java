package com.playground.common.dto;

import java.util.List;

public class PageResult<T> extends Result<List<T>> {

    private long total;
    private int page;
    private int size;

    private PageResult() {
    }

    private PageResult(int code, String message, List<T> data, long total, int page, int size) {
        super.setCode(code);
        super.setMessage(message);
        super.setData(data);
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public static <T> PageResult<T> of(List<T> list, long total, int page, int size) {
        return new PageResult<>(200, "success", list, total, page, size);
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }
}
