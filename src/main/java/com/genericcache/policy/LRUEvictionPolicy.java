package com.genericcache.policy;

import com.genericcache.interfaces.EvictionPolicy;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Least-Recently-Used eviction policy.
 *
 * <p>Evicts the key that has not been accessed for the longest time.
 * Backed by an access-ordered {@link LinkedHashMap}: the entry at the head
 * is always the least-recently-used one.
 *
 * <p>Typical use-case: general-purpose caches where recently accessed data
 * is more likely to be needed again soon (temporal locality).
 *
 * @param <K> type of cache keys
 */
public class LRUEvictionPolicy<K> implements EvictionPolicy<K> {

    private final LinkedHashMap<K, Boolean> accessOrder =
            new LinkedHashMap<>(16, 0.75f, true);

    @Override
    public void onKeyAccessed(K key) {
        accessOrder.remove(key);
        accessOrder.put(key, Boolean.TRUE);
    }

    @Override
    public void onKeyInserted(K key) {
        accessOrder.put(key, Boolean.TRUE);
    }

    @Override
    public void onKeyRemoved(K key) {
        accessOrder.remove(key);
    }

    @Override
    public Optional<K> evict() {
        if (accessOrder.isEmpty()) {
            return Optional.empty();
        }
        K lruKey = accessOrder.keySet().iterator().next();
        accessOrder.remove(lruKey);
        return Optional.of(lruKey);
    }
}
