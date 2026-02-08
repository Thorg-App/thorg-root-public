package com.asgard.core.cache

/**
 * Thread-safe cache with time-to-live (TTL) expiration.
 *
 * Entries automatically expire after the configured TTL duration.
 * All operations are thread-safe.
 *
 * @param K the type of keys
 * @param V the type of values
 */
interface ThreadSafeTtlCache<K : Any, V : Any> {

    /**
     * Associates the specified value with the specified key.
     * If the cache previously contained a value for the key, the old value is replaced.
     */
    suspend fun put(key: K, value: V)

    /**
     * Returns the value associated with the key, or null if not present or expired.
     */
    suspend fun getIfPresent(key: K): V?

    /**
     * Removes the entry for the specified key if present.
     */
    suspend fun invalidate(key: K)

    /**
     * Removes all entries from the cache.
     */
    suspend fun invalidateAll()
}
