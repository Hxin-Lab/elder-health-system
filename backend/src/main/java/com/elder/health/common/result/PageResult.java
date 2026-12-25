package com.elder.health.common.result;

import lombok.Data;

import java.util.List;

@Data
public class PageResult<T> {
    private List<T> records;
    private Long total;
    private Long page;
    private Long pageSize;

    public static <T> Result<PageResult<T>> success(List<T> list, long total, long page, long pageSize) {
        PageResult<T> p = new PageResult<>();
        p.records = list;
        p.total = total;
        p.page = page;
        p.pageSize = pageSize;
        return Result.success("查询成功", p);
    }
}
