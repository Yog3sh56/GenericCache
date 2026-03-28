package com.genericcache.interfaces;

import com.genericcache.model.EvictionCause;

/**
 * Callback interface for cache access events.
 *
 * <p>Implement this to be notified of hits, misses, puts, and evictions.
 * Multiple listeners can be registered on a single cache via
 * {@link com.genericcache.core.CacheBuilder#addStatsListener}.
 *
 * <p>Listeners are called synchronously. Implementations should be fast
 * and non-blocking.
 *
 * @param <K> type of cache keys
 */
public interface StatsListener<K> {

    /** Called when {@code get(key)} returns a non-expired value. */
    void onHit(K key);

    /** Called when {@code get(key)} finds no entry, or the entry is expired. */
    void onMiss(K key);

    /** Called after a new entry is written via {@code put}. */
    void onPut(K key);

    /** Called when an entry is removed from the cache for any reason. */
    void onEviction(K key, EvictionCause cause);
}
