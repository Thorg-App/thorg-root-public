package com.thorg.core.visitHistory.impl

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.cache.CaffeineTtlCache
import com.asgard.core.cache.ThreadSafeTtlCache
import com.thorg.core.data.core.NoteId
import com.thorg.core.visitHistory.RecentlyCreatedNoteTracker
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Implementation of [RecentlyCreatedNoteTracker] using a TTL cache.
 *
 * Notes are tracked as "recently created" for [ttl] duration (default 5 seconds),
 * after which they automatically expire from the cache.
 *
 * Expiration is automatic - no need to remove notes on delete (KISS principle).
 */
@ThreadSafe("Uses ThreadSafeTtlCache which is thread-safe.")
class RecentlyCreatedNoteTrackerImpl(
    private val cache: ThreadSafeTtlCache<NoteId, Unit>,
) : RecentlyCreatedNoteTracker {

    override suspend fun recordNoteCreated(noteId: NoteId) {
        cache.put(noteId, Unit)
    }

    override suspend fun isRecentlyCreated(noteId: NoteId): Boolean {
        return cache.getIfPresent(noteId) != null
    }

    companion object {
        /**
         * Default TTL for recently created note tracking.
         * Notes are considered "recently created" for 5 seconds.
         */
        val DEFAULT_TTL: Duration = 5.seconds

        /**
         * Creates a new instance with the default 5-second TTL.
         */
        fun create(ttl: Duration = DEFAULT_TTL): RecentlyCreatedNoteTrackerImpl {
            return RecentlyCreatedNoteTrackerImpl(
                cache = CaffeineTtlCache(ttl),
            )
        }
    }
}
