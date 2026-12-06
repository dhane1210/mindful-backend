package com.project.mindful.scheduling.internal.services;

import com.project.mindful.scheduling.internal.dtos.HospitalDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.SerializationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

@Component
@Slf4j
public class HospitalDirectoryCache {

    private static final String CACHE_NAME = "mindful:scheduling:hospital-directory:v1";
    private static final String KEY = "all";
    private final Cache cache;

    public HospitalDirectoryCache(RedisConnectionFactory connectionFactory,
                                  @Value("${mindful.hospital-cache.enabled}") boolean enabled,
                                  @Value("${mindful.hospital-cache.ttl}") Duration ttl) {
        if (!enabled) {
            cache = null;
            return;
        }
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("Hospital directory cache TTL must be positive");
        }
        var serializer = new Jackson2JsonRedisSerializer<>(HospitalDto[].class);
        var configuration = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
        var manager = RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(configuration)
                .build();
        cache = manager.getCache(CACHE_NAME);
    }

    public List<HospitalDto> read(Supplier<List<HospitalDto>> loadFromDatabase) {
        if (cache == null || TransactionSynchronizationManager.isActualTransactionActive()) {
            return loadFromDatabase.get();
        }
        try {
            var hospitals = cache.get(KEY, HospitalDto[].class);
            if (hospitals != null) {
                return Arrays.asList(hospitals);
            }
        } catch (DataAccessException | SerializationException exception) {
            log.warn("Hospital directory Redis read failed: {}", exception.toString());
            return loadFromDatabase.get();
        }

        var hospitals = loadFromDatabase.get();
        try {
            cache.put(KEY, hospitals.toArray(HospitalDto[]::new));
        } catch (DataAccessException | SerializationException exception) {
            log.warn("Hospital directory Redis put failed: {}", exception.toString());
        }
        return hospitals;
    }

    public void invalidateAfterCommit() {
        if (cache == null) {
            return;
        }
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evict();
                }
            });
        } else {
            evict();
        }
    }

    private void evict() {
        try {
            cache.evict(KEY);
        } catch (DataAccessException | SerializationException exception) {
            log.warn("Hospital directory Redis eviction failed: {}", exception.toString());
        }
    }
}
