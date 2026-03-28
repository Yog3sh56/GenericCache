package com.genericcache.policy;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Unit tests for {@link FIFOEvictionPolicy}.
 *
 * <p>FIFO evicts in strict insertion order, ignoring access patterns entirely.
 * The key that was inserted first is always the next candidate for eviction,
 * no matter how many times it has been accessed since.
 */
class FIFOEvictionPolicyTest {

    private final FIFOEvictionPolicy<String> policy = new FIFOEvictionPolicy<>();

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
    void evict_returnsFirstInsertedKey_regardlessOfAccessFrequency() {
        policy.onKeyInserted("first");
        policy.onKeyInserted("second");
        policy.onKeyInserted("third");

        assertThat(policy.evict(), is(Optional.of("first")));
    }

    @Test
    void evict_ignoresAccesses_andStillEvictsOldestInsertedKey() {
        policy.onKeyInserted("old");
        policy.onKeyInserted("new");

        policy.onKeyAccessed("old");
        policy.onKeyAccessed("old");
        policy.onKeyAccessed("old");

        assertThat(policy.evict(), is(Optional.of("old")));
    }

    @Test
    void onKeyRemoved_removesKeyFromQueue_soItIsSkippedDuringEviction() {
        policy.onKeyInserted("a");
        policy.onKeyInserted("b");

        policy.onKeyRemoved("a");

        assertThat(policy.evict(), is(Optional.of("b")));
    }

    @Test
    void consecutiveEvictions_returnKeysInInsertionOrder() {
        policy.onKeyInserted("first");
        policy.onKeyInserted("second");
        policy.onKeyInserted("third");

        policy.onKeyAccessed("third");
        policy.onKeyAccessed("second");
        policy.onKeyAccessed("first");

        assertThat("1st eviction returns first-inserted key",  policy.evict(), is(Optional.of("first")));
        assertThat("2nd eviction returns second-inserted key", policy.evict(), is(Optional.of("second")));
        assertThat("3rd eviction returns third-inserted key",  policy.evict(), is(Optional.of("third")));
        assertThat("queue is now empty",                       policy.evict(), is(Optional.empty()));
    }
}
