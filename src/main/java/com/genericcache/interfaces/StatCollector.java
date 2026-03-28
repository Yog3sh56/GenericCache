package com.genericcache.interfaces;

import com.genericcache.model.CacheStats;

/**
 * A {@link StatsListener} that also exposes a point-in-time snapshot of
 * the collected statistics and a reset operation.
 *
 * <p>Use this interface when you need to both <em>receive</em> events and
 * <em>query</em> aggregated numbers (e.g. hit rate, total evictions).
 *
 * @param <K> type of cache keys
 * @see com.genericcache.stats.InMemoryStatsCollector
 */
public interface StatCollector<K> extends StatsListener<K> {

    /**
     * Returns an immutable snapshot of the statistics accumulated so far.
     * The snapshot is consistent: all counters reflect the same point in time.
     */
    CacheStats getStats();

    /** Resets all counters back to zero. */
    void reset();
}
