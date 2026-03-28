package com.genericcache.model;

import org.junit.jupiter.api.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Unit tests for {@link CacheStats}.
 * Verifies all derived calculations (hit rate, miss rate, total requests)
 * and edge cases such as zero requests.
 */
class CacheStatsTest {

    @Test
    void hitRate_isZero_whenNoRequestsHaveBeenMade() {
        CacheStats stats = new CacheStats(0, 0, 0, 0);

        assertThat(stats.getHitRate(), is(0.0));
    }

    @Test
    void hitRate_isOne_whenEveryRequestWasAHit() {
        CacheStats stats = new CacheStats(/* hits */ 10, /* misses */ 0, /* puts */ 10, /* evictions */ 0);

        assertThat(stats.getHitRate(), is(1.0));
    }

    @Test
    void hitRate_isZero_whenEveryRequestWasAMiss() {
        CacheStats stats = new CacheStats(0, 5, 0, 0);

        assertThat(stats.getHitRate(), is(0.0));
    }

    @Test
    void hitRate_calculatesCorrectly_withMixedHitsAndMisses() {
        CacheStats stats = new CacheStats(/* hits */ 3, /* misses */ 1, /* puts */ 4, /* evictions */ 0);

        assertThat(stats.getHitRate(), closeTo(0.75, 0.001));
    }

    @Test
    void missRate_isZero_whenNoRequestsHaveBeenMade() {
        CacheStats stats = new CacheStats(0, 0, 0, 0);

        assertThat(stats.getMissRate(), is(0.0));
    }

    @Test
    void missRate_calculatesCorrectly_withMixedHitsAndMisses() {
        CacheStats stats = new CacheStats(3, 1, 4, 0);

        assertThat(stats.getMissRate(), closeTo(0.25, 0.001));
    }

    @Test
    void hitRateAndMissRate_sumToOne_whenRequestsExist() {
        CacheStats stats = new CacheStats(7, 3, 10, 0);

        assertThat(stats.getHitRate() + stats.getMissRate(), closeTo(1.0, 0.001));
    }

    @Test
    void totalRequests_isHitsPlusMisses() {
        CacheStats stats = new CacheStats(/* hits */ 7, /* misses */ 3, /* puts */ 10, /* evictions */ 2);

        assertThat(stats.getTotalRequests(), is(10L));
    }

    @Test
    void totalRequests_isZero_whenCacheHasNotBeenQueried() {
        CacheStats stats = new CacheStats(0, 0, 5, 0);

        assertThat(stats.getTotalRequests(), is(0L));
    }

    @Test
    void getters_returnExactValuesPassedToConstructor() {
        CacheStats stats = new CacheStats(11, 22, 33, 44);

        assertThat(stats.getHits(), is(11L));
        assertThat(stats.getMisses(), is(22L));
        assertThat(stats.getPuts(), is(33L));
        assertThat(stats.getEvictions(), is(44L));
    }

    @Test
    void toString_containsAllCountersAndHitRate() {
        CacheStats stats = new CacheStats(3, 1, 4, 0);
        String text = stats.toString();

        assertThat(text, containsString("hits=3"));
        assertThat(text, containsString("misses=1"));
        assertThat(text, containsString("puts=4"));
        assertThat(text, containsString("evictions=0"));
        assertThat(text, containsString("hitRate="));
    }
}
