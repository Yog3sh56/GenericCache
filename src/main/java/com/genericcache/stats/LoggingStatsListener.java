package com.genericcache.stats;

import com.genericcache.interfaces.StatsListener;
import com.genericcache.model.EvictionCause;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A {@link StatsListener} that logs cache events using the JDK's built-in
 * {@link java.util.logging} framework.
 *
 * <p>Log levels:
 * <ul>
 *   <li>{@link Level#FINE} — hits, misses, and puts (high-volume, verbose)
 *   <li>{@link Level#INFO} — evictions (lower volume, operationally relevant)
 * </ul>
 *
 * <p>Usage:
 * <pre>{@code
 * Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
 *     .addStatsListener(new LoggingStatsListener<>("product-cache"))
 *     .build();
 * }</pre>
 *
 * <p>To see {@code FINE} logs, configure the JDK logger level accordingly:
 * <pre>{@code
 * Logger.getLogger(LoggingStatsListener.class.getName()).setLevel(Level.FINE);
 * }</pre>
 *
 * @param <K> type of cache keys
 */
public class LoggingStatsListener<K> implements StatsListener<K> {

    private final String cacheName;
    private final Logger logger;

    /**
     * @param cacheName a short label for the cache (e.g. {@code "user-cache"}).
     *                  Appears in every log message produced by this listener.
     */
    public LoggingStatsListener(String cacheName) {
        this(cacheName, Logger.getLogger(LoggingStatsListener.class.getName()));
    }

    /**
     * Package-private constructor for testing: allows injecting a custom {@link Logger}
     * so tests can verify log messages without manipulating global JUL state.
     */
    LoggingStatsListener(String cacheName, Logger logger) {
        this.cacheName = cacheName;
        this.logger = logger;
    }

    @Override
    public void onHit(K key) {
        logger.fine(() -> String.format("[%s] HIT  key=%s", cacheName, key));
    }

    @Override
    public void onMiss(K key) {
        logger.fine(() -> String.format("[%s] MISS key=%s", cacheName, key));
    }

    @Override
    public void onPut(K key) {
        logger.fine(() -> String.format("[%s] PUT  key=%s", cacheName, key));
    }

    @Override
    public void onEviction(K key, EvictionCause cause) {
        logger.info(() -> String.format("[%s] EVICTED key=%s cause=%s", cacheName, key, cause));
    }
}
