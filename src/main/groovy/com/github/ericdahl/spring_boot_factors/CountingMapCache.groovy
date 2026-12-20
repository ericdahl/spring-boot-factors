package com.github.ericdahl.spring_boot_factors

import io.micrometer.core.instrument.MeterRegistry
import org.springframework.cache.Cache
import org.springframework.cache.concurrent.ConcurrentMapCache

import java.util.concurrent.Callable

class CountingMapCache implements Cache {

    final ConcurrentMapCache concurrentMapCache
    final MeterRegistry meterRegistry

    CountingMapCache(String name, MeterRegistry meterRegistry) {
        concurrentMapCache = new ConcurrentMapCache(name)
        this.meterRegistry = meterRegistry
    }

    @Override
    String getName() {
        return concurrentMapCache.getName()
    }

    @Override
    Object getNativeCache() {
        return concurrentMapCache.getNativeCache()
    }

    @Override
    Cache.ValueWrapper get(Object key) {
        Cache.ValueWrapper value = concurrentMapCache.get(key)
        increment(value ? "hits" : "misses")
        return value
    }

    @Override
    def <T> T get(Object key, Class<T> type) {
        T value = concurrentMapCache.get(key, type)
        increment(value ? "hits" : "misses")
        return value
    }

    @Override
    def <T> T get(Object key, Callable<T> valueLoader) {
        Cache.ValueWrapper value = get(key)
        if (value) {
            return (T) value.get()
        }
        T loaded = valueLoader.call()
        put(key, loaded)
        return loaded
    }

    @Override
    void put(Object key, Object value) {
        concurrentMapCache.put(key, value)
        increment("puts")
    }

    @Override
    Cache.ValueWrapper putIfAbsent(Object key, Object value) {
        if (null == concurrentMapCache.get(key)) {
            increment("puts")
            put(key, value)
        }
        return null
    }

    @Override
    void evict(Object key) {
        concurrentMapCache.evict(key)
    }

    @Override
    void clear() {
        concurrentMapCache.clear()
    }

    private increment(String metric) {
        meterRegistry.counter("cache." + concurrentMapCache.name + "." + metric).increment()
    }
}
