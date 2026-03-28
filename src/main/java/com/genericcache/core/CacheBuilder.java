package com.genericcache.core;

import com.genericcache.interfaces.Cache;
import com.genericcache.interfaces.EvictionListener;
import com.genericcache.interfaces.EvictionPolicy;
import com.genericcache.interfaces.StatsListener;
import com.genericcache.policy.LRUEvictionPolicy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Fluent builder for {@link GenericCache}.
 *
 * <p>Example:
 * <pre>{@code
 * InMemoryStatsCollector<String> stats = new InMemoryStatsCollector<>();
 *
 * Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
 *     .capacity(1000)
 *     .evictionPolicy(new LFUEvictionPolicy<>())
 *     .addStatsListener(stats)
 *     .addStatsListener(new LoggingStatsListener<>("my-cache"))
 *     .addEvictionListener((key, value, cause) -> audit.log(key, cause))
 *     .build();
 * }</pre>
 *
 * <p>Defaults:
 * <ul>
 *   <li>capacity: 100
 *   <li>evictionPolicy: {@link LRUEvictionPolicy}
 *   <li>no eviction or stats listeners
 * </ul>
 *
 * @param <K> type of cache keys
 * @param <V> type of cached values
 */
public class CacheBuilder<K, V> {

    private int capacity = 100;
    private EvictionPolicy<K> evictionPolicy = new LRUEvictionPolicy<>();
    private final List<EvictionListener<K, V>> evictionListeners = new ArrayList<>();
    private final List<StatsListener<K>> statsListeners = new ArrayList<>();

    private CacheBuilder() {}

    /** Creates a new builder with default settings. */
    public static <K, V> CacheBuilder<K, V> newBuilder() {
        return new CacheBuilder<>();
    }

    /**
     * Sets the maximum number of entries the cache may hold at one time.
     * When the cache is full, the eviction policy selects an entry to remove
     * before inserting the new one.
     *
     * @param capacity must be &gt; 0
     */
    public CacheBuilder<K, V> capacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero, got: " + capacity);
        }
        this.capacity = capacity;
        return this;
    }

    /**
     * Sets the eviction policy. Replaces the default {@link LRUEvictionPolicy}.
     * Common choices: {@link com.genericcache.policy.LRUEvictionPolicy},
     * {@link com.genericcache.policy.LFUEvictionPolicy},
     * {@link com.genericcache.policy.FIFOEvictionPolicy}.
     */
    public CacheBuilder<K, V> evictionPolicy(EvictionPolicy<K> policy) {
        this.evictionPolicy = Objects.requireNonNull(policy, "evictionPolicy must not be null");
        return this;
    }

    /**
     * Registers a listener that is called whenever an entry leaves the cache.
     * Multiple listeners are invoked in registration order.
     */
    public CacheBuilder<K, V> addEvictionListener(EvictionListener<K, V> listener) {
        evictionListeners.add(Objects.requireNonNull(listener, "evictionListener must not be null"));
        return this;
    }

    /**
     * Registers a listener that is called on cache hits, misses, puts, and evictions.
     * Multiple listeners are invoked in registration order.
     */
    public CacheBuilder<K, V> addStatsListener(StatsListener<K> listener) {
        statsListeners.add(Objects.requireNonNull(listener, "statsListener must not be null"));
        return this;
    }

    /** Builds and returns a new {@link Cache} with the configured settings. */
    public Cache<K, V> build() {
        return new GenericCache<>(capacity, evictionPolicy, evictionListeners, statsListeners);
    }
}
