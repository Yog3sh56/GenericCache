package com.genericcache.interfaces;

import java.util.Optional;

/**
 * Strategy interface for cache eviction ordering.
 *
 * <p>Implementations track which key should be evicted next when the cache
 * is full. The cache calls the {@code onKey*} hooks to keep the policy's
 * internal state in sync, and calls {@link #evict()} when a slot is needed.
 *
 * <p>Implementations do <em>not</em> hold references to cached values; they
 * only track keys and the metadata needed to decide eviction order.
 *
 * @param <K> type of cache keys
 */
public interface EvictionPolicy<K> {

    /**
     * Called by the cache after a successful {@code get} for {@code key}.
     * Policies that depend on recency (e.g. LRU) use this to update their ordering.
     */
    void onKeyAccessed(K key);

    /**
     * Called by the cache after a new key has been inserted via {@code put}.
     * Policies must start tracking {@code key} after this call.
     */
    void onKeyInserted(K key);

    /**
     * Called by the cache when a key is removed for any reason
     * (explicit invalidation, TTL expiry, or capacity eviction).
     * Policies must stop tracking {@code key} after this call.
     */
    void onKeyRemoved(K key);

    /**
     * Selects and returns the key that should be evicted, removing it from
     * the policy's internal tracking. Returns {@link Optional#empty()} if
     * there is nothing to evict.
     *
     * <p>The cache will remove the returned key from its store and fire
     * eviction listeners. The policy must not call {@link #onKeyRemoved}
     * itself for the returned key.
     */
    Optional<K> evict();
}
