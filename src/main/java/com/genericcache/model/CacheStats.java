package com.genericcache.model;

/**
 * An immutable snapshot of cache access statistics at a point in time.
 *
 * <p>Obtain an instance from {@link com.genericcache.interfaces.StatCollector#getStats()}.
 */
public final class CacheStats {

    private final long hits;
    private final long misses;
    private final long puts;
    private final long evictions;

    public CacheStats(long hits, long misses, long puts, long evictions) {
        this.hits = hits;
        this.misses = misses;
        this.puts = puts;
        this.evictions = evictions;
    }

    /** Total number of {@code get} calls that returned a live value. */
    public long getHits() {
        return hits;
    }

    /** Total number of {@code get} calls that returned {@code null} (absent or expired). */
    public long getMisses() {
        return misses;
    }

    /** Total number of {@code put} calls. */
    public long getPuts() {
        return puts;
    }

    /** Total number of entries removed for any {@link EvictionCause}. */
    public long getEvictions() {
        return evictions;
    }

    /** Total number of {@code get} calls (hits + misses). */
    public long getTotalRequests() {
        return hits + misses;
    }

    /**
     * Fraction of {@code get} calls that were cache hits.
     * Returns {@code 0.0} if no requests have been made yet.
     */
    public double getHitRate() {
        long total = getTotalRequests();
        return total == 0 ? 0.0 : (double) hits / total;
    }

    /**
     * Fraction of {@code get} calls that were cache misses.
     * Returns {@code 0.0} if no requests have been made yet.
     */
    public double getMissRate() {
        long total = getTotalRequests();
        return total == 0 ? 0.0 : (double) misses / total;
    }

    @Override
    public String toString() {
        return String.format(
                "CacheStats{hits=%d, misses=%d, hitRate=%.1f%%, puts=%d, evictions=%d}",
                hits, misses, getHitRate() * 100, puts, evictions);
    }
}
