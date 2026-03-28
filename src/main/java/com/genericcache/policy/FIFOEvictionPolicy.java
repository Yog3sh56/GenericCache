package com.genericcache.policy;

import com.genericcache.interfaces.EvictionPolicy;

import java.util.LinkedList;
import java.util.Optional;
import java.util.Queue;

/**
 * First-In, First-Out eviction policy.
 *
 * <p>Evicts keys in the order they were inserted, regardless of how often or
 * how recently they have been accessed. The oldest inserted key is always the
 * next candidate for eviction.
 *
 * <p>Typical use-case: time-series or log-like caches where newer data is
 * always preferred and access patterns do not indicate future reuse.
 *
 * @param <K> type of cache keys
 */
public class FIFOEvictionPolicy<K> implements EvictionPolicy<K> {

    private final Queue<K> insertionOrder = new LinkedList<>();

    @Override
    public void onKeyAccessed(K key) {
    }

    @Override
    public void onKeyInserted(K key) {
        insertionOrder.offer(key);
    }

    @Override
    public void onKeyRemoved(K key) {
        insertionOrder.remove(key);
    }

    @Override
    public Optional<K> evict() {
        K key = insertionOrder.poll();
        return Optional.ofNullable(key);
    }
}
