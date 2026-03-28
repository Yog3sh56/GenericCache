package com.genericcache.stats;

import com.genericcache.interfaces.StatCollector;
import com.genericcache.model.CacheStats;
import com.genericcache.model.EvictionCause;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe, in-memory implementation of {@link StatCollector}.
 *
 * <p>Counts hits, misses, puts, and evictions using {@link AtomicLong}s so
 * that {@link #getStats()} can be called from any thread without locking.
 *
 * <p>Usage:
 * <pre>{@code
 * InMemoryStatsCollector<String> stats = new InMemoryStatsCollector<>();
 *
 * Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
 *     .addStatsListener(stats)
 *     .build();
 *
 * // ... use the cache ...
 *
 * System.out.println(stats.getStats());
 * // CacheStats{hits=42, misses=8, hitRate=84.0%, puts=50, evictions=0}
 * }</pre>
 *
 * @param <K> type of cache keys
 */
public class InMemoryStatsCollector<K> implements StatCollector<K> {

    private final AtomicLong hits      = new AtomicLong();
    private final AtomicLong misses    = new AtomicLong();
    private final AtomicLong puts      = new AtomicLong();
    private final AtomicLong evictions = new AtomicLong();

    @Override
    public void onHit(K key) {
        hits.incrementAndGet();
    }

    @Override
    public void onMiss(K key) {
        misses.incrementAndGet();
    }

    @Override
    public void onPut(K key) {
        puts.incrementAndGet();
    }

    @Override
    public void onEviction(K key, EvictionCause cause) {
        evictions.incrementAndGet();
    }

    @Override
    public CacheStats getStats() {
        return new CacheStats(hits.get(), misses.get(), puts.get(), evictions.get());
    }

    @Override
    public void reset() {
        hits.set(0);
        misses.set(0);
        puts.set(0);
        evictions.set(0);
    }
}
