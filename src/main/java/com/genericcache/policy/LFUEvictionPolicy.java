package com.genericcache.policy;

import com.genericcache.interfaces.EvictionPolicy;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Least-Frequently-Used eviction policy.
 *
 * <p>Evicts the key that has been accessed the fewest times. When multiple
 * keys share the same minimum frequency, the one inserted earliest among
 * them is chosen (FIFO tie-breaking).
 *
 * <p>Internally maintained with two maps:
 * <ul>
 *   <li>{@code frequencies} — maps each key to its current access count.
 *   <li>{@code frequencyBuckets} — a {@link TreeMap} from access count to an
 *       ordered set of keys with that count, so the minimum-frequency bucket
 *       is always at {@code firstEntry()}.
 * </ul>
 *
 * <p>Typical use-case: caches where hot items should be protected and cold
 * items should be evicted regardless of recency.
 *
 * @param <K> type of cache keys
 */
public class LFUEvictionPolicy<K> implements EvictionPolicy<K> {

    private final Map<K, Integer> frequencies = new HashMap<>();
    private final TreeMap<Integer, LinkedHashSet<K>> frequencyBuckets = new TreeMap<>();

    @Override
    public void onKeyAccessed(K key) {
        Integer currentFreq = frequencies.get(key);
        if (currentFreq == null) {
            return;
        }

        int newFreq = currentFreq + 1;
        frequencies.put(key, newFreq);

        removeFromBucket(key, currentFreq);
        addToBucket(key, newFreq);
    }

    @Override
    public void onKeyInserted(K key) {
        frequencies.put(key, 1);
        addToBucket(key, 1);
    }

    @Override
    public void onKeyRemoved(K key) {
        Integer freq = frequencies.remove(key);
        if (freq != null) {
            removeFromBucket(key, freq);
        }
    }

    @Override
    public Optional<K> evict() {
        if (frequencyBuckets.isEmpty()) {
            return Optional.empty();
        }

        Map.Entry<Integer, LinkedHashSet<K>> lowestFreqBucket = frequencyBuckets.firstEntry();
        K lfuKey = lowestFreqBucket.getValue().iterator().next();

        lowestFreqBucket.getValue().remove(lfuKey);
        if (lowestFreqBucket.getValue().isEmpty()) {
            frequencyBuckets.remove(lowestFreqBucket.getKey());
        }
        frequencies.remove(lfuKey);

        return Optional.of(lfuKey);
    }

    private void addToBucket(K key, int freq) {
        frequencyBuckets.computeIfAbsent(freq, f -> new LinkedHashSet<>()).add(key);
    }

    private void removeFromBucket(K key, int freq) {
        LinkedHashSet<K> bucket = frequencyBuckets.get(freq);
        if (bucket == null) return;
        bucket.remove(key);
        if (bucket.isEmpty()) {
            frequencyBuckets.remove(freq);
        }
    }
}
