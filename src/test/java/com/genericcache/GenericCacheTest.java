package com.genericcache;

import com.genericcache.core.CacheBuilder;
import com.genericcache.interfaces.Cache;
import com.genericcache.model.CacheStats;
import com.genericcache.model.EvictionCause;
import com.genericcache.policy.FIFOEvictionPolicy;
import com.genericcache.policy.LFUEvictionPolicy;
import com.genericcache.policy.LRUEvictionPolicy;
import com.genericcache.stats.InMemoryStatsCollector;
import com.genericcache.stats.LoggingStatsListener;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * End-to-end tests for the cache library.
 *
 * <p>Each test represents a realistic usage scenario. All components — the
 * cache, eviction policies, and stat/eviction listeners — are used together
 * as a library consumer would use them, with no test doubles.
 */
class GenericCacheTest {

    @Test
    void scenario_lruCache_evictsMostStaleEntry_whenCapacityIsReached() {
        InMemoryStatsCollector<String> stats = new InMemoryStatsCollector<>();

        Cache<String, String> userCache = CacheBuilder.<String, String>newBuilder()
                .capacity(3)
                .evictionPolicy(new LRUEvictionPolicy<>())
                .addStatsListener(stats)
                .build();

        userCache.put("user:1", "Alice");
        userCache.put("user:2", "Bob");
        userCache.put("user:3", "Carol");

        userCache.get("user:1");
        userCache.get("user:2");

        userCache.put("user:4", "Dave");

        assertThat("LRU entry should be evicted",           userCache.get("user:3"), is(nullValue()));
        assertThat("recently accessed entry must survive",  userCache.get("user:1"), is("Alice"));
        assertThat("recently accessed entry must survive",  userCache.get("user:2"), is("Bob"));
        assertThat("newly inserted entry must be present",  userCache.get("user:4"), is("Dave"));
    }

    @Test
    void scenario_lruCache_statsReflectHitsAndMisses() {
        InMemoryStatsCollector<String> stats = new InMemoryStatsCollector<>();

        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .addStatsListener(stats)
                .build();

        cache.put("a", "1");
        cache.put("b", "2");

        cache.get("a");
        cache.get("a");
        cache.get("b");
        cache.get("x");
        cache.get("y");

        CacheStats snapshot = stats.getStats();
        assertThat(snapshot.getHits(),      is(3L));
        assertThat(snapshot.getMisses(),    is(2L));
        assertThat(snapshot.getHitRate(),   closeTo(0.6, 0.001));
        assertThat(snapshot.getPuts(),      is(2L));
    }

    @Test
    void scenario_lfuCache_evictsLeastFrequentlyAccessedProduct() {
        Cache<Integer, String> productCache = CacheBuilder.<Integer, String>newBuilder()
                .capacity(3)
                .evictionPolicy(new LFUEvictionPolicy<>())
                .build();

        productCache.put(1, "Laptop");
        productCache.put(2, "Mouse");
        productCache.put(3, "Keyboard");

        productCache.get(1); productCache.get(1); productCache.get(1);
        productCache.get(2);

        productCache.put(4, "Monitor");

        assertThat("least-frequently-used product evicted", productCache.get(3), is(nullValue()));
        assertThat(productCache.get(1), is("Laptop"));
        assertThat(productCache.get(2), is("Mouse"));
        assertThat(productCache.get(4), is("Monitor"));
    }

    @Test
    void scenario_fifoCache_evictsOldestLogEntry_regardlessOfHowOftenItWasAccessed() {
        Cache<Integer, String> logCache = CacheBuilder.<Integer, String>newBuilder()
                .capacity(3)
                .evictionPolicy(new FIFOEvictionPolicy<>())
                .build();

        logCache.put(1, "Log entry 1");
        logCache.put(2, "Log entry 2");
        logCache.put(3, "Log entry 3");

        logCache.get(1); logCache.get(1); logCache.get(1);

        logCache.put(4, "Log entry 4");

        assertThat("FIFO evicts the first-inserted entry regardless of access count",
                logCache.get(1), is(nullValue()));
        assertThat(logCache.get(2), is("Log entry 2"));
        assertThat(logCache.get(3), is("Log entry 3"));
        assertThat(logCache.get(4), is("Log entry 4"));
    }

    @Test
    void scenario_sessionCache_expiredSessionReturnsNull() throws InterruptedException {
        List<String> expiredSessions = new ArrayList<>();

        Cache<String, String> sessionCache = CacheBuilder.<String, String>newBuilder()
                .addEvictionListener((sessionId, userId, cause) -> {
                    if (cause == EvictionCause.EXPIRED) {
                        expiredSessions.add(sessionId);
                    }
                })
                .build();

        sessionCache.put("sess:abc", "user:1", Duration.ofMillis(50));
        sessionCache.put("sess:xyz", "user:2");

        Thread.sleep(100);

        assertThat("expired session returns null",         sessionCache.get("sess:abc"), is(nullValue()));
        assertThat("non-expiring session stays alive",     sessionCache.get("sess:xyz"), is("user:2"));
        assertThat("eviction listener was called for TTL", expiredSessions, contains("sess:abc"));
    }

    @Test
    void scenario_sessionCache_entryIsAccessible_beforeTtlElapses() throws InterruptedException {
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder().build();

        cache.put("token", "bearer-xyz", Duration.ofSeconds(10));
        Thread.sleep(20);

        assertThat(cache.get("token"), is("bearer-xyz"));
    }

    @Test
    void scenario_multipleStatsListeners_allReceiveTheSameEvents() {
        InMemoryStatsCollector<String> primaryStats = new InMemoryStatsCollector<>();
        InMemoryStatsCollector<String> auditStats   = new InMemoryStatsCollector<>();

        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .addStatsListener(primaryStats)
                .addStatsListener(auditStats)
                .addStatsListener(new LoggingStatsListener<>("e2e-test-cache"))
                .build();

        cache.put("k1", "v1");
        cache.put("k2", "v2");
        cache.get("k1");
        cache.get("k3");

        assertThat(primaryStats.getStats().getHits(),   is(1L));
        assertThat(primaryStats.getStats().getMisses(), is(1L));
        assertThat(primaryStats.getStats().getPuts(),   is(2L));

        assertThat(auditStats.getStats().getHits(),     is(1L));
        assertThat(auditStats.getStats().getMisses(),   is(1L));
        assertThat(auditStats.getStats().getPuts(),     is(2L));
    }

    @Test
    void scenario_multipleEvictionListeners_allNotifiedOnEviction() {
        List<String> primaryEvictions = new ArrayList<>();
        List<String> auditEvictions   = new ArrayList<>();

        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .capacity(2)
                .addEvictionListener((key, value, cause) -> primaryEvictions.add(key))
                .addEvictionListener((key, value, cause) -> auditEvictions.add(key))
                .build();

        cache.put("a", "1");
        cache.put("b", "2");
        cache.put("c", "3");

        assertThat(primaryEvictions, contains("a"));
        assertThat(auditEvictions,   contains("a"));
    }

    @Test
    void scenario_replacingAnExistingKey_updatesValueWithoutIncreasingSize() {
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder().build();

        cache.put("config.timeout", "30s");
        cache.put("config.timeout", "60s");

        assertThat(cache.size(), is(1));
        assertThat(cache.get("config.timeout"), is("60s"));
    }

    @Test
    void scenario_explicitInvalidation_removesEntry_andNotifiesListeners() {
        List<EvictionCause> causes = new ArrayList<>();

        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .addEvictionListener((key, value, cause) -> causes.add(cause))
                .build();

        cache.put("key", "value");
        cache.invalidate("key");

        assertThat(cache.get("key"), is(nullValue()));
        assertThat(causes, contains(EvictionCause.EXPLICIT));
    }

    @Test
    void scenario_clearEvictsAllEntries_andNotifiesListenersForEach() {
        List<String> evictedKeys = new ArrayList<>();

        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .addEvictionListener((key, value, cause) -> evictedKeys.add(key))
                .build();

        cache.put("a", "1");
        cache.put("b", "2");
        cache.put("c", "3");
        cache.clear();

        assertThat(cache.size(), is(0));
        assertThat(evictedKeys, containsInAnyOrder("a", "b", "c"));
    }

    @Test
    void scenario_statsCollector_canBeResetBetweenMeasurementWindows() {
        InMemoryStatsCollector<String> stats = new InMemoryStatsCollector<>();
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .addStatsListener(stats)
                .build();

        cache.put("k", "v");
        cache.get("k");
        cache.get("x");

        stats.reset();

        cache.get("k");

        CacheStats window2 = stats.getStats();
        assertThat("only window-2 events should be counted", window2.getHits(),   is(1L));
        assertThat("only window-2 events should be counted", window2.getMisses(), is(0L));
    }

    @Test
    void scenario_evictionCauses_areReportedAccurately_forCapacityExpiredAndExplicit()
            throws InterruptedException {

        List<EvictionCause> observedCauses = new ArrayList<>();

        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .capacity(1)
                .addEvictionListener((key, value, cause) -> observedCauses.add(cause))
                .build();

        cache.put("first", "v1");
        cache.put("second", "v2");

        cache.put("temp", "v3", Duration.ofMillis(30));
        Thread.sleep(60);
        cache.invalidate("second");
        cache.get("temp");

        cache.put("permanent", "v4");
        cache.invalidate("permanent");

        assertThat(observedCauses, hasItem(EvictionCause.CAPACITY));
        assertThat(observedCauses, hasItem(EvictionCause.EXPIRED));
        assertThat(observedCauses, hasItem(EvictionCause.EXPLICIT));
    }
}
