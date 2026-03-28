package com.genericcache.core;

import com.genericcache.interfaces.Cache;
import com.genericcache.interfaces.EvictionListener;
import com.genericcache.interfaces.EvictionPolicy;
import com.genericcache.interfaces.StatsListener;
import com.genericcache.model.EvictionCause;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Thread-safe, bounded cache backed by a pluggable {@link EvictionPolicy}.
 *
 * <p>Use {@link CacheBuilder} to construct instances:
 * <pre>{@code
 * Cache<String, User> cache = CacheBuilder.<String, User>newBuilder()
 *     .capacity(500)
 *     .evictionPolicy(new LRUEvictionPolicy<>())
 *     .addStatsListener(new LoggingStatsListener<>("user-cache"))
 *     .build();
 * }</pre>
 *
 * <p><b>Thread safety:</b> all public methods are guarded by a single
 * {@link ReentrantLock}. Eviction and stats listeners are called while the
 * lock is held; they must not call back into this cache.
 *
 * @param <K> type of cache keys
 * @param <V> type of cached values
 */
public class GenericCache<K, V> implements Cache<K, V> {

    private final int capacity;
    private final Map<K, CacheEntry<V>> store;
    private final EvictionPolicy<K> evictionPolicy;
    private final List<EvictionListener<K, V>> evictionListeners;
    private final List<StatsListener<K>> statsListeners;
    private final ReentrantLock lock = new ReentrantLock();

    GenericCache(
            int capacity,
            EvictionPolicy<K> evictionPolicy,
            List<EvictionListener<K, V>> evictionListeners,
            List<StatsListener<K>> statsListeners) {

        this.capacity = capacity;
        this.store = new HashMap<>(capacity);
        this.evictionPolicy = evictionPolicy;
        this.evictionListeners = Collections.unmodifiableList(new ArrayList<>(evictionListeners));
        this.statsListeners = Collections.unmodifiableList(new ArrayList<>(statsListeners));
    }

    @Override
    public V get(K key) {
        lock.lock();
        try {
            CacheEntry<V> entry = store.get(key);

            if (entry == null) {
                notifyMiss(key);
                return null;
            }

            if (entry.isExpired()) {
                removeAndNotify(key, entry.value, EvictionCause.EXPIRED);
                notifyMiss(key);
                return null;
            }

            evictionPolicy.onKeyAccessed(key);
            notifyHit(key);
            return entry.value;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void put(K key, V value) {
        put(key, value, null);
    }

    @Override
    public void put(K key, V value, Duration ttl) {
        lock.lock();
        try {
            if (store.containsKey(key)) {
                evictionPolicy.onKeyRemoved(key);
            } else if (store.size() >= capacity) {
                evictOne();
            }

            Instant expiresAt = (ttl != null) ? Instant.now().plus(ttl) : null;
            store.put(key, new CacheEntry<>(value, expiresAt));
            evictionPolicy.onKeyInserted(key);
            notifyPut(key);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void invalidate(K key) {
        lock.lock();
        try {
            CacheEntry<V> entry = store.get(key);
            if (entry != null) {
                removeAndNotify(key, entry.value, EvictionCause.EXPLICIT);
            }
        } finally {
            lock.unlock();
        }
    }

    @Override
    public int size() {
        lock.lock();
        try {
            return store.size();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void clear() {
        lock.lock();
        try {
            new ArrayList<>(store.entrySet())
                    .forEach(e -> removeAndNotify(e.getKey(), e.getValue().value, EvictionCause.EXPLICIT));
        } finally {
            lock.unlock();
        }
    }

    private void evictOne() {
        Optional<K> victim = evictionPolicy.evict();
        victim.ifPresent(key -> {
            CacheEntry<V> entry = store.remove(key);
            if (entry != null) {
                notifyEviction(key, entry.value, EvictionCause.CAPACITY);
            }
        });
    }

    private void removeAndNotify(K key, V value, EvictionCause cause) {
        store.remove(key);
        evictionPolicy.onKeyRemoved(key);
        notifyEviction(key, value, cause);
    }

    private void notifyHit(K key) {
        statsListeners.forEach(l -> l.onHit(key));
    }

    private void notifyMiss(K key) {
        statsListeners.forEach(l -> l.onMiss(key));
    }

    private void notifyPut(K key) {
        statsListeners.forEach(l -> l.onPut(key));
    }

    private void notifyEviction(K key, V value, EvictionCause cause) {
        evictionListeners.forEach(l -> l.onEviction(key, value, cause));
        statsListeners.forEach(l -> l.onEviction(key, cause));
    }
}
