package com.elder.health.common.utils;

import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

@Component
public class SpringContextHolder implements ApplicationContextAware {

    private static ApplicationContext applicationContext;

    @Override
    public void setApplicationContext(@NonNull ApplicationContext ctx) throws BeansException {
        applicationContext = ctx;
    }

    public static <T> T getBean(Class<T> clazz) {
        assertContextAvailable();
        return applicationContext.getBean(clazz);
    }

    private static void assertContextAvailable() {
        if (applicationContext == null) {
            throw new IllegalStateException("应用上下文尚未初始化，请检查 SpringContextHolder 是否已注册");
        }
    }
}
