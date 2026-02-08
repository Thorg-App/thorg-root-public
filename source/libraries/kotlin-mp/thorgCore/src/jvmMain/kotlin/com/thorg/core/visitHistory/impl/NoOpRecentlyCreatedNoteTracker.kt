package com.thorg.core.visitHistory.impl

import com.thorg.core.data.core.NoteId
import com.thorg.core.visitHistory.RecentlyCreatedNoteTracker

/**
 * No-op implementation of [RecentlyCreatedNoteTracker] that never tracks notes as recently created.
 *
 * Useful for tests that want to verify min visitation threshold behavior without
 * the "recently created" override logic interfering.
 */
class NoOpRecentlyCreatedNoteTracker : RecentlyCreatedNoteTracker {
    override suspend fun recordNoteCreated(noteId: NoteId) {
        // No-op: intentionally do nothing
    }

    override suspend fun isRecentlyCreated(noteId: NoteId): Boolean {
        // Always return false: no note is ever considered "recently created"
        return false
    }
}
