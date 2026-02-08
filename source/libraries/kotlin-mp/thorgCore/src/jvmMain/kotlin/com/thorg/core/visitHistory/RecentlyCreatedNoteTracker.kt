package com.thorg.core.visitHistory

import com.thorg.core.data.core.NoteId

/**
 * Tracks notes that were recently created to enable
 * [Override of Minimum visitation threshold on note creation](thorg://notes/2gw4dznqxnq0e48r230topw)
 * functionality.
 *
 * Notes are considered "recently created" for a configurable TTL duration (typically 5 seconds),
 * after which they expire naturally from the tracker.
 *
 * Thread-safe: All operations are safe to call from multiple coroutines.
 */
interface RecentlyCreatedNoteTracker {

    /**
     * Records that a note was just created.
     * The note will be considered "recently created" until the TTL expires.
     */
    suspend fun recordNoteCreated(noteId: NoteId)

    /**
     * Checks if a note was recently created (still within the TTL window).
     *
     * @return true if the note was recently created and hasn't expired yet, false otherwise
     */
    suspend fun isRecentlyCreated(noteId: NoteId): Boolean
}
