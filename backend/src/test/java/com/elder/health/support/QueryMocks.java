package com.elder.health.support;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import org.mockito.Answers;
import org.mockito.Mockito;

import java.util.Set;

public final class QueryMocks {
    private QueryMocks() {}

    @SuppressWarnings("unchecked")
    public static <T> LambdaQueryChainWrapper<T> query() {
        // Compare 接口的链式方法擦除后返回 Object，RETURNS_SELF 无法识别；终结方法仍使用默认返回值。
        Set<String> fluent = Set.of("eq", "ne", "in", "notIn", "last", "orderByDesc", "orderByAsc");
        return Mockito.mock(LambdaQueryChainWrapper.class, invocation ->
                fluent.contains(invocation.getMethod().getName()) ? invocation.getMock()
                        : Answers.RETURNS_DEFAULTS.answer(invocation));
    }
}
