package com.genericcache.policy;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Unit tests for {@link LFUEvictionPolicy}.
 *
 * <p>Frequency accounting:
 * <ul>
 *   <li>A key starts at frequency 1 when first inserted via {@code onKeyInserted}.
 *   <li>Each call to {@code onKeyAccessed} increments that frequency by 1.
 * </ul>
 *
 * <p>Tie-breaking: when multiple keys share the same minimum frequency the
 * one that was inserted earliest (FIFO) is chosen for eviction.
 */
class LFUEvictionPolicyTest {

    private final LFUEvictionPolicy<String> policy = new LFUEvictionPolicy<>();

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
    void evict_withNoAccesses_returnsFirstInsertedKey_becauseAllFrequenciesAreEqual() {
        policy.onKeyInserted("first");
        policy.onKeyInserted("second");
        policy.onKeyInserted("third");

        assertThat(policy.evict(), is(Optional.of("first")));
    }

    @Test
    void evict_returnsKeyWithLowestFrequency_regardlessOfInsertionOrder() {
        policy.onKeyInserted("low");
        policy.onKeyInserted("high");

        policy.onKeyAccessed("high");

        assertThat(policy.evict(), is(Optional.of("low")));
    }

    @Test
    void evict_breaksTies_byPickingOldestInsertedKeyAmongEqualFrequencies() {
        policy.onKeyInserted("alpha");
        policy.onKeyInserted("beta");
        policy.onKeyInserted("gamma");

        assertThat(policy.evict(), is(Optional.of("alpha")));
    }

    @Test
    void evict_removesTheEvictedKeyFromTracking_soItIsNotReturnedAgain() {
        policy.onKeyInserted("a");
        policy.onKeyInserted("b");

        policy.evict();

        assertThat(policy.evict(), is(Optional.of("b")));
    }

    @Test
    void onKeyAccessed_incrementsFrequency_movingKeyOutOfLowestBucket() {
        policy.onKeyInserted("rarely-used");
        policy.onKeyInserted("frequently-used");

        policy.onKeyAccessed("frequently-used");
        policy.onKeyAccessed("frequently-used");
        policy.onKeyAccessed("frequently-used");

        assertThat(policy.evict(), is(Optional.of("rarely-used")));
    }

    @Test
    void onKeyRemoved_stopsTrackingTheKey_soItIsSkippedDuringEviction() {
        policy.onKeyInserted("a");
        policy.onKeyInserted("b");

        policy.onKeyRemoved("a");

        assertThat(policy.evict(), is(Optional.of("b")));
    }

    @Test
    void consecutiveEvictions_returnKeysInFrequencyOrder() {
        policy.onKeyInserted("a");
        policy.onKeyInserted("b");
        policy.onKeyInserted("c");

        policy.onKeyAccessed("b");
        policy.onKeyAccessed("c");
        policy.onKeyAccessed("c");

        assertThat("lowest freq is 'a'",  policy.evict(), is(Optional.of("a")));
        assertThat("next lowest is 'b'",  policy.evict(), is(Optional.of("b")));
        assertThat("highest freq is 'c'", policy.evict(), is(Optional.of("c")));
    }

    @Test
    void reinsertingKey_afterEviction_resetsItsFrequencyToOne() {
        policy.onKeyInserted("a");
        policy.onKeyInserted("b");

        policy.onKeyAccessed("b");

        policy.evict();

        policy.onKeyInserted("a");

        assertThat(policy.evict(), is(Optional.of("a")));
    }
}
