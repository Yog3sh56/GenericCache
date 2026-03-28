package com.genericcache.stats;

import com.genericcache.model.CacheStats;
import com.genericcache.model.EvictionCause;
import org.junit.jupiter.api.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Unit tests for {@link InMemoryStatsCollector}.
 *
 * <p>Verifies that each event callback increments the correct counter,
 * that {@link InMemoryStatsCollector#getStats()} returns an accurate snapshot,
 * and that {@link InMemoryStatsCollector#reset()} brings all counters back to zero.
 */
class InMemoryStatsCollectorTest {

    private final InMemoryStatsCollector<String> collector = new InMemoryStatsCollector<>();

    @Test
    void allCounters_areZero_beforeAnyEventsAreReceived() {
        CacheStats stats = collector.getStats();

        assertThat(stats.getHits(),      is(0L));
        assertThat(stats.getMisses(),    is(0L));
        assertThat(stats.getPuts(),      is(0L));
        assertThat(stats.getEvictions(), is(0L));
    }

    @Test
    void onHit_incrementsHitCounterByOne() {
        collector.onHit("key");

        assertThat(collector.getStats().getHits(), is(1L));
    }

    @Test
    void onHit_calledMultipleTimes_countsEveryCall() {
        collector.onHit("a");
        collector.onHit("b");
        collector.onHit("c");

        assertThat(collector.getStats().getHits(), is(3L));
    }

    @Test
    void onHit_doesNotAffectOtherCounters() {
        collector.onHit("key");

        CacheStats stats = collector.getStats();
        assertThat(stats.getMisses(),    is(0L));
        assertThat(stats.getPuts(),      is(0L));
        assertThat(stats.getEvictions(), is(0L));
    }

    @Test
    void onMiss_incrementsMissCounterByOne() {
        collector.onMiss("key");

        assertThat(collector.getStats().getMisses(), is(1L));
    }

    @Test
    void onMiss_calledMultipleTimes_countsEveryCall() {
        collector.onMiss("x");
        collector.onMiss("y");

        assertThat(collector.getStats().getMisses(), is(2L));
    }

    @Test
    void onMiss_doesNotAffectOtherCounters() {
        collector.onMiss("key");

        CacheStats stats = collector.getStats();
        assertThat(stats.getHits(),      is(0L));
        assertThat(stats.getPuts(),      is(0L));
        assertThat(stats.getEvictions(), is(0L));
    }

    @Test
    void onPut_incrementsPutCounterByOne() {
        collector.onPut("key");

        assertThat(collector.getStats().getPuts(), is(1L));
    }

    @Test
    void onPut_doesNotAffectOtherCounters() {
        collector.onPut("key");

        CacheStats stats = collector.getStats();
        assertThat(stats.getHits(),      is(0L));
        assertThat(stats.getMisses(),    is(0L));
        assertThat(stats.getEvictions(), is(0L));
    }

    @Test
    void onEviction_incrementsEvictionCounterByOne() {
        collector.onEviction("key", EvictionCause.CAPACITY);

        assertThat(collector.getStats().getEvictions(), is(1L));
    }

    @Test
    void onEviction_countsAllCauses_asOneEvictionEach() {
        collector.onEviction("a", EvictionCause.CAPACITY);
        collector.onEviction("b", EvictionCause.EXPIRED);
        collector.onEviction("c", EvictionCause.EXPLICIT);

        assertThat(collector.getStats().getEvictions(), is(3L));
    }

    @Test
    void onEviction_doesNotAffectOtherCounters() {
        collector.onEviction("key", EvictionCause.CAPACITY);

        CacheStats stats = collector.getStats();
        assertThat(stats.getHits(),   is(0L));
        assertThat(stats.getMisses(), is(0L));
        assertThat(stats.getPuts(),   is(0L));
    }

    @Test
    void getStats_returnsCorrectSnapshot_afterMixedEvents() {
        collector.onPut("k1");
        collector.onPut("k2");
        collector.onHit("k1");
        collector.onHit("k1");
        collector.onMiss("k3");
        collector.onEviction("k2", EvictionCause.CAPACITY);

        CacheStats stats = collector.getStats();
        assertThat(stats.getPuts(),      is(2L));
        assertThat(stats.getHits(),      is(2L));
        assertThat(stats.getMisses(),    is(1L));
        assertThat(stats.getEvictions(), is(1L));
    }

    @Test
    void getStats_hitRate_isCalculatedFromLiveCounters() {
        collector.onHit("a");
        collector.onHit("b");
        collector.onMiss("c");

        assertThat(collector.getStats().getHitRate(), closeTo(2.0 / 3.0, 0.001));
    }

    @Test
    void reset_clearsAllCountersToZero() {
        collector.onHit("a");
        collector.onMiss("b");
        collector.onPut("c");
        collector.onEviction("d", EvictionCause.EXPLICIT);

        collector.reset();

        CacheStats stats = collector.getStats();
        assertThat(stats.getHits(),      is(0L));
        assertThat(stats.getMisses(),    is(0L));
        assertThat(stats.getPuts(),      is(0L));
        assertThat(stats.getEvictions(), is(0L));
    }

    @Test
    void reset_allowsCountingToResumeFromZero() {
        collector.onHit("before-reset");
        collector.reset();

        collector.onHit("after-reset");

        assertThat(collector.getStats().getHits(), is(1L));
    }
}
