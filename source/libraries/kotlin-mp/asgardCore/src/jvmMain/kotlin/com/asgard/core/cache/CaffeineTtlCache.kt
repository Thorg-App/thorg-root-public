package com.asgard.core.cache

import com.asgard.core.annotation.ThreadSafe
import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.toJavaDuration

/**
 * Thread-safe TTL cache implementation backed by Caffeine.
 *
 * Uses a Mutex to ensure thread safety for all operations.
 * While Caffeine itself is thread-safe, the mutex provides explicit
 * synchronization guarantees for coroutine-based access patterns.
 *
 * @param K the type of keys (must be non-null)
 * @param V the type of values (must be non-null)
 * @param ttl the time-to-live duration for cache entries
 */
@ThreadSafe("Uses mutex to ensure thread safety.")
class CaffeineTtlCache<K : Any, V : Any>(
    ttl: Duration,
) : ThreadSafeTtlCache<K, V> {

    private val mutex = Mutex()

    private val cache: Cache<K, V> = Caffeine.newBuilder()
        .expireAfterWrite(ttl.toJavaDuration())
        .build()

    override suspend fun put(key: K, value: V) {
        mutex.withLock {
            cache.put(key, value)
        }
    }

    override suspend fun getIfPresent(key: K): V? =
        mutex.withLock {
            cache.getIfPresent(key)
        }

    override suspend fun invalidate(key: K) {
        mutex.withLock {
            cache.invalidate(key)
        }
    }

    override suspend fun invalidateAll() {
        mutex.withLock {
            cache.invalidateAll()
        }
    }
}
