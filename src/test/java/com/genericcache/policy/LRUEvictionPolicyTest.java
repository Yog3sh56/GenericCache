package com.genericcache.policy;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Unit tests for {@link LRUEvictionPolicy}.
 *
 * <p>Each test operates on a fresh policy instance so there is no shared state
 * between tests. Tests verify the ordering invariant: the key that was accessed
 * least recently is always the next candidate for eviction.
 */
class LRUEvictionPolicyTest {

    private final LRUEvictionPolicy<String> policy = new LRUEvictionPolicy<>();

    @Test
    void evict_returnsEmpty_whenNothingHasBeenInserted() {
        assertThat(policy.evict(), is(Optional.empty()));
    }

    @Test
    void evict_returnsTheKey_whenOnlySingleEntryIsTracked() {
        policy.onKeyInserted("only");

        assertThat(policy.evict(), is(Optional.of("only")));
    }

    @Test
    void evict_afterRemovingLastEntry_returnsEmpty() {
        policy.onKeyInserted("a");
        policy.evict();

        assertThat(policy.evict(), is(Optional.empty()));
    }

    @Test
    void evict_withNoAccesses_returnsFirstInsertedKey() {
        policy.onKeyInserted("first");
        policy.onKeyInserted("second");
        policy.onKeyInserted("third");

        assertThat(policy.evict(), is(Optional.of("first")));
    }

    @Test
    void evict_afterAccessingOldestKey_returnsNextOldest() {
        policy.onKeyInserted("a");
        policy.onKeyInserted("b");
        policy.onKeyInserted("c");

        policy.onKeyAccessed("a");

        assertThat(policy.evict(), is(Optional.of("b")));
    }

    @Test
    void evict_afterAccessingAllKeysInReverseOrder_returnsLastAccessedFirst() {
        policy.onKeyInserted("a");
        policy.onKeyInserted("b");
        policy.onKeyInserted("c");

        policy.onKeyAccessed("a");
        policy.onKeyAccessed("b");
        policy.onKeyAccessed("c");

        assertThat(policy.evict(), is(Optional.of("a")));
    }

    @Test
    void evict_removesTheEvictedKeyFromTracking_soItIsNotReturnedAgain() {
        policy.onKeyInserted("a");
        policy.onKeyInserted("b");

        policy.evict();

        assertThat(policy.evict(), is(Optional.of("b")));
    }

    @Test
    void onKeyRemoved_stopsTrackingTheKey_soItIsSkippedDuringEviction() {
        policy.onKeyInserted("a");
        policy.onKeyInserted("b");

        policy.onKeyRemoved("a");

        assertThat(policy.evict(), is(Optional.of("b")));
    }

    @Test
    void onKeyAccessed_promotesKey_makingItLessLikelyToBeEvicted() {
        policy.onKeyInserted("old");
        policy.onKeyInserted("new");

        policy.onKeyAccessed("old");

        assertThat(policy.evict(), is(Optional.of("new")));
    }

    @Test
    void consecutiveEvictions_returnKeysInLruOrder() {
        policy.onKeyInserted("a");
        policy.onKeyInserted("b");
        policy.onKeyInserted("c");

        policy.onKeyAccessed("a");

        assertThat("first eviction should be LRU key 'b'",  policy.evict(), is(Optional.of("b")));
        assertThat("second eviction should be next LRU 'c'", policy.evict(), is(Optional.of("c")));
        assertThat("third eviction should be MRU key 'a'",   policy.evict(), is(Optional.of("a")));
        assertThat("no more keys remain",                     policy.evict(), is(Optional.empty()));
    }
}
