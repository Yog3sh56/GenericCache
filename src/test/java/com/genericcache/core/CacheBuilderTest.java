package com.genericcache.core;

import com.genericcache.interfaces.Cache;
import com.genericcache.interfaces.EvictionListener;
import com.genericcache.interfaces.EvictionPolicy;
import com.genericcache.interfaces.StatsListener;
import com.genericcache.model.EvictionCause;
import com.genericcache.policy.FIFOEvictionPolicy;
import com.genericcache.policy.LFUEvictionPolicy;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link CacheBuilder}.
 *
 * <p>Tests verify default configuration, custom configuration, and that
 * registered listeners are wired up correctly in the built cache.
 * Mockito is used programmatically — no annotation-based setup.
 */
class CacheBuilderTest {

    @Test
    void build_withDefaults_returnsAFunctionalCache() {
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder().build();

        cache.put("key", "value");
        assertThat(cache.get("key"), is("value"));
    }

    @Test
    void build_withDefaults_startsWith_sizeZero() {
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder().build();

        assertThat(cache.size(), is(0));
    }

    @Test
    void build_defaultCapacityIs100_andEvictsOnTheHundredAndFirstEntry() {
        Cache<Integer, String> cache = CacheBuilder.<Integer, String>newBuilder().build();

        for (int i = 0; i < 100; i++) {
            cache.put(i, "value-" + i);
        }
        assertThat("cache should be full at 100 entries", cache.size(), is(100));

        cache.put(100, "overflow");

        assertThat("LRU evicts one entry so size stays at 100", cache.size(), is(100));
    }

    @Test
    void capacity_setsMaximumEntryLimit() {
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .capacity(3)
                .build();

        cache.put("a", "1");
        cache.put("b", "2");
        cache.put("c", "3");
        cache.put("d", "4");

        assertThat(cache.size(), is(3));
    }

    @Test
    void capacity_throwsIllegalArgumentException_forZero() {
        assertThrows(IllegalArgumentException.class,
                () -> CacheBuilder.newBuilder().capacity(0));
    }

    @Test
    void capacity_throwsIllegalArgumentException_forNegativeValue() {
        assertThrows(IllegalArgumentException.class,
                () -> CacheBuilder.newBuilder().capacity(-5));
    }

    @Test
    void evictionPolicy_usesProvidedPolicy_insteadOfDefault() {
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .capacity(2)
                .evictionPolicy(new FIFOEvictionPolicy<>())
                .build();

        cache.put("first", "1");
        cache.put("second", "2");

        cache.get("first");
        cache.get("first");

        cache.put("third", "3");

        assertThat("FIFO must evict the oldest-inserted key 'first'",
                cache.get("first"), is(nullValue()));
        assertThat(cache.get("second"), is("2"));
        assertThat(cache.get("third"), is("3"));
    }

    @Test
    void evictionPolicy_throwsNullPointerException_whenNullIsProvided() {
        assertThrows(NullPointerException.class,
                () -> CacheBuilder.newBuilder().evictionPolicy(null));
    }

    @Test
    @SuppressWarnings("unchecked")
    void addStatsListener_registeredListener_receivesHitEvents() {
        StatsListener<String> listener = mock(StatsListener.class);
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .addStatsListener(listener)
                .build();

        cache.put("k", "v");
        cache.get("k");

        verify(listener).onHit("k");
    }

    @Test
    @SuppressWarnings("unchecked")
    void addStatsListener_registeredListener_receivesMissEvents() {
        StatsListener<String> listener = mock(StatsListener.class);
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .addStatsListener(listener)
                .build();

        cache.get("absent");

        verify(listener).onMiss("absent");
    }

    @Test
    @SuppressWarnings("unchecked")
    void addStatsListener_multipleListeners_allReceiveTheSameEvents() {
        StatsListener<String> first  = mock(StatsListener.class);
        StatsListener<String> second = mock(StatsListener.class);
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .addStatsListener(first)
                .addStatsListener(second)
                .build();

        cache.put("k", "v");
        cache.get("k");

        verify(first).onPut("k");
        verify(first).onHit("k");
        verify(second).onPut("k");
        verify(second).onHit("k");
    }

    @Test
    void addStatsListener_throwsNullPointerException_whenNullIsProvided() {
        assertThrows(NullPointerException.class,
                () -> CacheBuilder.newBuilder().addStatsListener(null));
    }

    @Test
    @SuppressWarnings("unchecked")
    void addEvictionListener_registeredListener_receivesEvictionEvents() {
        EvictionListener<String, String> listener = mock(EvictionListener.class);
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .capacity(1)
                .addEvictionListener(listener)
                .build();

        cache.put("first", "v1");
        cache.put("second", "v2");

        verify(listener).onEviction("first", "v1", EvictionCause.CAPACITY);
    }

    @Test
    @SuppressWarnings("unchecked")
    void addEvictionListener_multipleListeners_allReceiveEvictionEvents() {
        EvictionListener<String, String> first  = mock(EvictionListener.class);
        EvictionListener<String, String> second = mock(EvictionListener.class);
        Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
                .capacity(1)
                .addEvictionListener(first)
                .addEvictionListener(second)
                .build();

        cache.put("a", "1");
        cache.put("b", "2");

        verify(first).onEviction("a", "1", EvictionCause.CAPACITY);
        verify(second).onEviction("a", "1", EvictionCause.CAPACITY);
    }

    @Test
    void addEvictionListener_throwsNullPointerException_whenNullIsProvided() {
        assertThrows(NullPointerException.class,
                () -> CacheBuilder.newBuilder().addEvictionListener(null));
    }

    @Test
    void builderMethods_returnTheSameBuilderInstance_forFluentChaining() {
        CacheBuilder<String, String> builder = CacheBuilder.newBuilder();

        assertThat(builder.capacity(10), sameInstance(builder));
        assertThat(builder.evictionPolicy(new LFUEvictionPolicy<>()), sameInstance(builder));
    }
}
