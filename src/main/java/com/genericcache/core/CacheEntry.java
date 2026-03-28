package com.genericcache.core;

import java.time.Instant;

final class CacheEntry<V> {

    final V value;
    final Instant expiresAt;

    CacheEntry(V value) {
        this.value = value;
        this.expiresAt = null;
    }

    CacheEntry(V value, Instant expiresAt) {
        this.value = value;
        this.expiresAt = expiresAt;
    }

    boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }
}
