package com.genericcache.core;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Unit tests for {@link CacheEntry}.
 *
 * <p>{@code CacheEntry} is package-private, so this test lives in the
 * {@code com.genericcache.core} package to access it directly.
 *
 * <p>Tests cover the three TTL variants:
 * <ul>
 *   <li>No expiry (eternal entries)
 *   <li>Future expiry (entry is still live)
 *   <li>Past expiry (entry should be treated as expired)
 * </ul>
 */
class CacheEntryTest {

    @Test
    void value_isReturnedUnchanged_forEntryWithNoTtl() {
        CacheEntry<String> entry = new CacheEntry<>("hello");

        assertThat(entry.value, is("hello"));
    }

    @Test
    void value_isReturnedUnchanged_forEntryWithTtl() {
        CacheEntry<Integer> entry = new CacheEntry<>(42, Instant.now().plusSeconds(60));

        assertThat(entry.value, is(42));
    }

    @Test
    void isExpired_returnsFalse_whenNoExpiryWasSet() {
        CacheEntry<String> eternal = new CacheEntry<>("value");

        assertThat(eternal.isExpired(), is(false));
    }

    @Test
    void isExpired_returnsFalse_whenExpiryIsInTheFuture() {
        Instant farFuture = Instant.now().plusSeconds(3600);
        CacheEntry<String> entry = new CacheEntry<>("value", farFuture);

        assertThat(entry.isExpired(), is(false));
    }

    @Test
    void isExpired_returnsTrue_whenExpiryIsInThePast() {
        Instant alreadyPast = Instant.now().minusSeconds(1);
        CacheEntry<String> entry = new CacheEntry<>("value", alreadyPast);

        assertThat(entry.isExpired(), is(true));
    }

    @Test
    void isExpired_returnsTrue_whenExpiryIsWellInThePast() {
        Instant longAgo = Instant.EPOCH;
        CacheEntry<String> entry = new CacheEntry<>("stale", longAgo);

        assertThat(entry.isExpired(), is(true));
    }

    @Test
    void expiresAt_isNull_forEternalEntries() {
        CacheEntry<String> entry = new CacheEntry<>("value");

        assertThat(entry.expiresAt, is(nullValue()));
    }

    @Test
    void expiresAt_matchesTheInstantPassedToConstructor() {
        Instant expiry = Instant.parse("2030-01-01T00:00:00Z");
        CacheEntry<String> entry = new CacheEntry<>("value", expiry);

        assertThat(entry.expiresAt, is(expiry));
    }
}
