package com.genericcache.interfaces;

import com.genericcache.model.EvictionCause;

/**
 * Callback interface invoked whenever an entry leaves the cache.
 *
 * <p>Listeners are called synchronously inside the cache operation that
 * triggered the eviction. Implementations should be fast and non-blocking.
 *
 * @param <K> type of cache keys
 * @param <V> type of cached values
 */
public interface EvictionListener<K, V> {

    /**
     * Called when an entry is removed from the cache.
     *
     * @param key   the evicted key
     * @param value the evicted value
     * @param cause the reason the entry was removed
     */
    void onEviction(K key, V value, EvictionCause cause);
}
