package com.thorg.core.visitHistory.data

import com.asgard.core.annotation.ThreadSafe
import com.thorg.core.data.core.NoteId
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@ThreadSafe
class LastVisitEventsCache {
  private val lastEventsCache: MutableMap<NoteId, VisitHistoryEvent> = mutableMapOf()
  private val mutex = Mutex()

  suspend fun replaceAll(events: Map<NoteId, VisitHistoryEvent>) {
    mutex.withLock {
      this.lastEventsCache.clear()
      this.lastEventsCache.putAll(events)
    }
  }

  suspend fun put(
    noteId: NoteId,
    toVisitHistoryEvent: VisitHistoryEvent,
  ) {
    mutex.withLock {
      this.lastEventsCache.put(noteId, toVisitHistoryEvent)
    }
  }

  suspend fun get(noteId: NoteId): VisitHistoryEvent? {
    mutex.withLock {
      return this.lastEventsCache.get(noteId)
    }
  }
}
