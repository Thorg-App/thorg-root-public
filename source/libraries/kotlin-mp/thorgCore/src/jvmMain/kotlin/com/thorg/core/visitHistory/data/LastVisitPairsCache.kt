package com.thorg.core.visitHistory.data

import com.asgard.core.annotation.ThreadSafe
import com.thorg.core.data.core.NoteId
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Thread-safe cache storing the last [VisitPair] for each note.
 *
 * Used to track the last recorded pair per note for validation purposes
 * (preventing overlapping pairs).
 */
@ThreadSafe
class LastVisitPairsCache {
  private val lastPairsCache: MutableMap<NoteId, VisitPair> = mutableMapOf()
  private val mutex = Mutex()

  suspend fun replaceAll(pairs: Map<NoteId, VisitPair>) {
    mutex.withLock {
      this.lastPairsCache.clear()
      this.lastPairsCache.putAll(pairs)
    }
  }

  suspend fun put(
    noteId: NoteId,
    visitPair: VisitPair,
  ) {
    mutex.withLock {
      this.lastPairsCache[noteId] = visitPair
    }
  }

  suspend fun get(noteId: NoteId): VisitPair? {
    mutex.withLock {
      return this.lastPairsCache[noteId]
    }
  }
}
