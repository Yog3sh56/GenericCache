package com.genericcache.core;

import com.genericcache.interfaces.Cache;
import com.genericcache.interfaces.EvictionListener;
import com.genericcache.interfaces.EvictionPolicy;
import com.genericcache.interfaces.StatsListener;
import com.genericcache.model.EvictionCause;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link GenericCache}.
 *
 * <p>All dependencies ({@link EvictionPolicy}, {@link StatsListener}, and
 * {@link EvictionListener}) are replaced with Mockito mocks so each test
 * exercises only the {@link GenericCache} logic in isolation.
 *
 * <p>Mocks are created programmatically — no Mockito annotations are used.
 */
@SuppressWarnings("unchecked")
class GenericCacheUnitTest {

    private final EvictionPolicy<String>          evictionPolicy   = mock(EvictionPolicy.class);
    private final StatsListener<String>           statsListener    = mock(StatsListener.class);
    private final EvictionListener<String, String> evictionListener = mock(EvictionListener.class);

    private final Cache<String, String> cache = CacheBuilder.<String, String>newBuilder()
            .capacity(3)
            .evictionPolicy(evictionPolicy)
            .addStatsListener(statsListener)
            .addEvictionListener(evictionListener)
            .build();

    @Test
    void put_newKey_callsOnKeyInserted_onTheEvictionPolicy() {
        cache.put("k1", "v1");

        verify(evictionPolicy).onKeyInserted("k1");
    }

    @Test
    void put_newKey_notifiesStatsListenerWithPutEvent() {
        cache.put("k1", "v1");

        verify(statsListener).onPut("k1");
    }

    @Test
    void put_newKey_doesNotFireEvictionListener() {
        cache.put("k1", "v1");

        verify(evictionListener, never()).onEviction(any(), any(), any());
    }

    @Test
    void put_newKey_doesNotCallEvict_whenBelowCapacity() {
        cache.put("k1", "v1");
        cache.put("k2", "v2");

        verify(evictionPolicy, never()).evict();
    }

    @Test
    void put_existingKey_callsOnKeyRemoved_thenOnKeyInserted() {
        cache.put("k1", "v1");
        cache.put("k1", "updated");

        verify(evictionPolicy, times(1)).onKeyRemoved("k1");
        verify(evictionPolicy, times(2)).onKeyInserted("k1");
    }

    @Test
    void put_existingKey_doesNotFireEvictionListener() {
        cache.put("k1", "v1");
        cache.put("k1", "v2");

        verify(evictionListener, never()).onEviction(any(), any(), any());
    }

    @Test
    void put_existingKey_doesNotIncreaseSize() {
        cache.put("k1", "v1");
        cache.put("k1", "updated");

        assertThat(cache.size(), is(1));
    }

    @Test
    void put_existingKey_updatesTheStoredValue() {
        cache.put("k1", "original");
        cache.put("k1", "updated");

        assertThat(cache.get("k1"), is("updated"));
    }

    @Test
    void put_existingKey_doesNotCallEvict() {
        cache.put("k1", "v1");
        cache.put("k1", "v2");

        verify(evictionPolicy, never()).evict();
    }

    @Test
    void put_whenCacheIsAtCapacity_callsEvictOnTheEvictionPolicy() {
        when(evictionPolicy.evict()).thenReturn(Optional.of("k1"));
        fillCacheToCapacity();

        cache.put("k4", "v4");

        verify(evictionPolicy).evict();
    }

    @Test
    void put_whenCacheIsAtCapacity_removesVictimFromStore() {
        when(evictionPolicy.evict()).thenReturn(Optional.of("k1"));
        fillCacheToCapacity();

        cache.put("k4", "v4");

        assertThat(cache.get("k1"), is(nullValue()));
    }

    @Test
    void put_whenCacheIsAtCapacity_firesEvictionListenerWithCapacityCause() {
        when(evictionPolicy.evict()).thenReturn(Optional.of("k1"));
        fillCacheToCapacity();

        cache.put("k4", "v4");

        verify(evictionListener).onEviction("k1", "v1", EvictionCause.CAPACITY);
    }

    @Test
    void put_whenCacheIsAtCapacity_notifiesStatsListenerWithCapacityCause() {
        when(evictionPolicy.evict()).thenReturn(Optional.of("k1"));
        fillCacheToCapacity();

        cache.put("k4", "v4");

        verify(statsListener).onEviction("k1", EvictionCause.CAPACITY);
    }

    @Test
    void put_whenEvictReturnsEmpty_doesNotFireEvictionListener() {
        when(evictionPolicy.evict()).thenReturn(Optional.empty());
        fillCacheToCapacity();

        cache.put("k4", "v4");

        verify(evictionListener, never()).onEviction(any(), any(), any());
    }

    @Test
    void get_presentKey_returnsTheStoredValue() {
        cache.put("k1", "v1");

        assertThat(cache.get("k1"), is("v1"));
    }

    @Test
    void get_presentKey_callsOnKeyAccessed_onTheEvictionPolicy() {
        cache.put("k1", "v1");

        cache.get("k1");

        verify(evictionPolicy).onKeyAccessed("k1");
    }

    @Test
    void get_presentKey_notifiesStatsListenerWithHitEvent() {
        cache.put("k1", "v1");

        cache.get("k1");

        verify(statsListener).onHit("k1");
    }

    @Test
    void get_presentKey_doesNotNotifyMiss() {
        cache.put("k1", "v1");

        cache.get("k1");

        verify(statsListener, never()).onMiss(any());
    }

    @Test
    void get_absentKey_returnsNull() {
        assertThat(cache.get("does-not-exist"), is(nullValue()));
    }

    @Test
    void get_absentKey_notifiesStatsListenerWithMissEvent() {
        cache.get("missing");

        verify(statsListener).onMiss("missing");
    }

    @Test
    void get_absentKey_doesNotCallOnKeyAccessed() {
        cache.get("missing");

        verify(evictionPolicy, never()).onKeyAccessed(any());
    }

    @Test
    void get_absentKey_doesNotFireEvictionListener() {
        cache.get("missing");

        verify(evictionListener, never()).onEviction(any(), any(), any());
    }

    @Test
    void get_expiredKey_returnsNull() throws InterruptedException {
        cache.put("k1", "v1", Duration.ofMillis(30));
        Thread.sleep(60);

        assertThat(cache.get("k1"), is(nullValue()));
    }

    @Test
    void get_expiredKey_removesEntryFromStore() throws InterruptedException {
        cache.put("k1", "v1", Duration.ofMillis(30));
        Thread.sleep(60);
        cache.get("k1");

        assertThat(cache.size(), is(0));
    }

    @Test
    void get_expiredKey_callsOnKeyRemoved_onTheEvictionPolicy() throws InterruptedException {
        cache.put("k1", "v1", Duration.ofMillis(30));
        Thread.sleep(60);

        cache.get("k1");

        verify(evictionPolicy).onKeyRemoved("k1");
    }

    @Test
    void get_expiredKey_firesEvictionListenerWithExpiredCause() throws InterruptedException {
        cache.put("k1", "v1", Duration.ofMillis(30));
        Thread.sleep(60);

        cache.get("k1");

        verify(evictionListener).onEviction("k1", "v1", EvictionCause.EXPIRED);
    }

    @Test
    void get_expiredKey_notifiesStatsListenerWithMissEvent() throws InterruptedException {
        cache.put("k1", "v1", Duration.ofMillis(30));
        Thread.sleep(60);

        cache.get("k1");

        verify(statsListener).onMiss("k1");
    }

    @Test
    void get_expiredKey_doesNotNotifyHit() throws InterruptedException {
        cache.put("k1", "v1", Duration.ofMillis(30));
        Thread.sleep(60);

        cache.get("k1");

        verify(statsListener, never()).onHit(any());
    }

    @Test
    void invalidate_presentKey_removesItFromStore() {
        cache.put("k1", "v1");
        cache.invalidate("k1");

        assertThat(cache.get("k1"), is(nullValue()));
    }

    @Test
    void invalidate_presentKey_callsOnKeyRemoved_onTheEvictionPolicy() {
        cache.put("k1", "v1");
        cache.invalidate("k1");

        verify(evictionPolicy).onKeyRemoved("k1");
    }

    @Test
    void invalidate_presentKey_firesEvictionListenerWithExplicitCause() {
        cache.put("k1", "v1");
        cache.invalidate("k1");

        verify(evictionListener).onEviction("k1", "v1", EvictionCause.EXPLICIT);
    }

    @Test
    void invalidate_presentKey_notifiesStatsListenerWithExplicitCause() {
        cache.put("k1", "v1");
        cache.invalidate("k1");

        verify(statsListener).onEviction("k1", EvictionCause.EXPLICIT);
    }

    @Test
    void invalidate_absentKey_doesNotFireEvictionListener() {
        cache.invalidate("non-existent");

        verify(evictionListener, never()).onEviction(any(), any(), any());
    }

    @Test
    void invalidate_absentKey_doesNotCallOnKeyRemoved() {
        cache.invalidate("non-existent");

        verify(evictionPolicy, never()).onKeyRemoved(any());
    }

    @Test
    void clear_removesAllEntries_sizeBecomesZero() {
        cache.put("k1", "v1");
        cache.put("k2", "v2");

        cache.clear();

        assertThat(cache.size(), is(0));
    }

    @Test
    void clear_firesEvictionListenerForEveryEntry_withExplicitCause() {
        cache.put("k1", "v1");
        cache.put("k2", "v2");

        cache.clear();

        verify(evictionListener).onEviction("k1", "v1", EvictionCause.EXPLICIT);
        verify(evictionListener).onEviction("k2", "v2", EvictionCause.EXPLICIT);
    }

    @Test
    void clear_onEmptyCache_doesNotFireEvictionListener() {
        cache.clear();

        verify(evictionListener, never()).onEviction(any(), any(), any());
    }

    @Test
    void size_isZero_onFreshCache() {
        assertThat(cache.size(), is(0));
    }

    @Test
    void size_incrementsByOne_afterEachNewPut() {
        cache.put("k1", "v1");
        assertThat(cache.size(), is(1));

        cache.put("k2", "v2");
        assertThat(cache.size(), is(2));
    }

    @Test
    void size_decrementsByOne_afterInvalidate() {
        cache.put("k1", "v1");
        cache.put("k2", "v2");

        cache.invalidate("k1");

        assertThat(cache.size(), is(1));
    }

    private void fillCacheToCapacity() {
        cache.put("k1", "v1");
        cache.put("k2", "v2");
        cache.put("k3", "v3");
    }
}
