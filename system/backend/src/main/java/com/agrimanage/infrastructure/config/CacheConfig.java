package com.agrimanage.infrastructure.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * CR-AGRI-003: 农忙季弹性并发扩容 — 缓存层配置
 * 当前使用 ConcurrentMapCache（JVM内存缓存），无需外部Redis依赖
 * 云服务器部署后可切换为RedisCacheManager获得分布式缓存能力
 */
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        ConcurrentMapCacheManager manager = new ConcurrentMapCacheManager();
        manager.setCacheNames(List.of("inventory", "credit-profiles", "products"));
        return manager;
    }
}
