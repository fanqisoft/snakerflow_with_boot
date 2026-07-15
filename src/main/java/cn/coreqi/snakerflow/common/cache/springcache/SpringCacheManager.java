package cn.coreqi.snakerflow.common.cache.springcache;

import cn.coreqi.snakerflow.common.cache.Cache;
import cn.coreqi.snakerflow.common.exception.CacheException;
import cn.coreqi.snakerflow.common.cache.CacheManager;

public class SpringCacheManager implements CacheManager {
    private final org.springframework.cache.CacheManager springCacheManager;

    public SpringCacheManager(org.springframework.cache.CacheManager springCacheManager) {
        this.springCacheManager = springCacheManager;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <K, V> Cache<K, V> getCache(String name) throws CacheException {
        org.springframework.cache.Cache springCache = springCacheManager.getCache(name);
        if (springCache == null) {
            throw new CacheException("Spring cache target not found for name: " + name);
        }
        return new SpringCacheWrapper<>(springCache);
    }

    @Override
    public void destroy() throws CacheException {
        // Spring-managed cache lifecycle is managed by Spring Container, nothing to do here.
    }

    private static class SpringCacheWrapper<K, V> implements Cache<K, V> {
        private final org.springframework.cache.Cache springCache;

        public SpringCacheWrapper(org.springframework.cache.Cache springCache) {
            this.springCache = springCache;
        }

        @Override
        @SuppressWarnings("unchecked")
        public V get(K key) throws CacheException {
            try {
                org.springframework.cache.Cache.ValueWrapper wrapper = springCache.get(key);
                return wrapper != null ? (V) wrapper.get() : null;
            } catch (Exception e) {
                throw new CacheException(e);
            }
        }

        @Override
        @SuppressWarnings("unchecked")
        public V put(K key, V value) throws CacheException {
            try {
                V previous = get(key);
                springCache.put(key, value);
                return previous;
            } catch (Exception e) {
                throw new CacheException(e);
            }
        }

        @Override
        public V remove(K key) throws CacheException {
            try {
                V previous = get(key);
                springCache.evict(key);
                return previous;
            } catch (Exception e) {
                throw new CacheException(e);
            }
        }

        @Override
        public void clear() throws CacheException {
            try {
                springCache.clear();
            } catch (Exception e) {
                throw new CacheException(e);
            }
        }
    }
}
