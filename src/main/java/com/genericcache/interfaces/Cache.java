package com.genericcache.interfaces;

import java.time.Duration;

/**
 * Core cache interface. Supports basic get/put/invalidate operations,
 * optional per-entry TTL, and introspection via size().
 *
 * @param <K> type of cache keys
 * @param <V> type of cached values
 */
public interface Cache<K, V> {

    /**
     * Returns the cached value for {@code key}, or {@code null} if absent or expired.
     * Triggers a hit or miss event on all registered {@link StatsListener}s.
     */
    V get(K key);

    /**
     * Inserts or replaces the entry for {@code key} with no expiry.
     * If the cache is at capacity, the eviction policy selects an entry to remove first.
     */
    void put(K key, V value);

    /**
     * Inserts or replaces the entry for {@code key} with the given {@code ttl}.
     * The entry is treated as expired (and will return {@code null} on get) after the TTL elapses.
     */
    void put(K key, V value, Duration ttl);

    /**
     * Explicitly removes the entry for {@code key}, notifying eviction listeners
     * with cause {@link com.genericcache.model.EvictionCause#EXPLICIT}.
     * No-op if the key is not present.
     */
    void invalidate(K key);

    /** Returns the number of entries currently in the cache. */
    int size();

    /**
     * Removes all entries, notifying eviction listeners for each one
     * with cause {@link com.genericcache.model.EvictionCause#EXPLICIT}.
     */
    void clear();
}

