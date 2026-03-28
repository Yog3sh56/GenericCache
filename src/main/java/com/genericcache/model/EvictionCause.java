package com.genericcache.model;

/**
 * The reason an entry was removed from the cache.
 */
public enum EvictionCause {

    /** The cache was full and this entry was selected by the eviction policy to free a slot. */
    CAPACITY,

    /** The entry's TTL elapsed; it was lazily removed on the next access attempt. */
    EXPIRED,

    /** The caller explicitly removed the entry via {@code invalidate()} or {@code clear()}. */
    EXPLICIT
}
