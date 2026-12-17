package com.commercehub.product.config;

import lombok.extern.slf4j.Slf4j;

import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;

@Slf4j
public class RedisCacheErrorHandler implements CacheErrorHandler {

    @Override
    public void handleCacheGetError(
            RuntimeException exception,
            Cache cache,
            Object key) {

        log.warn(
                "Redis GET failed. Cache: {}, Key: {}. " +
                        "Falling back to database.",
                cache.getName(),
                key,
                exception
        );
    }

    @Override
    public void handleCachePutError(
            RuntimeException exception,
            Cache cache,
            Object key,
            Object value) {

        log.warn(
                "Redis PUT failed. Cache: {}, Key: {}.",
                cache.getName(),
                key,
                exception
        );
    }

    @Override
    public void handleCacheEvictError(
            RuntimeException exception,
            Cache cache,
            Object key) {

        log.error(
                "Redis eviction failed. Cache: {}, Key: {}.",
                cache.getName(),
                key,
                exception
        );

        throw exception;
    }

    @Override
    public void handleCacheClearError(
            RuntimeException exception,
            Cache cache) {

        log.error(
                "Redis cache clear failed. Cache: {}.",
                cache.getName(),
                exception
        );

        throw exception;
    }
}