package com.thorg.core.visitHistory.impl.persistence

import com.asgard.core.collections.list.sort.MergeSorted
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.data.value.noteId
import com.asgard.core.extensions.toVal
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.core.Vault
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import com.thorg.core.visitHistory.data.LastVisitPairsCache
import com.thorg.core.visitHistory.data.VisitPairsBundle
import com.thorg.core.visitHistory.data.VisitFilesForNote
import com.thorg.core.visitHistory.data.VisitPair
import com.thorg.core.visitHistory.data.VisitPairWriteRequest
import com.thorg.core.visitHistory.impl.VisitHistoryServiceImpl
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface VisitHistoryPersistenceLayer {
  val haveAllVisitEventsBeenAttemptedToReadIn: Boolean

  suspend fun persistVisitPair(request: VisitPairWriteRequest)

  suspend fun getAllVisitEventsForUser(vaults: List<Vault>): VisitPairsBundle

  suspend fun readInLastVisitPairsForUserDuringInit(vaults: List<Vault>): Map<NoteId, VisitPair>

  companion object {
    fun create(
      visitHistoryFileLocator: VisitHistoryFileLocator,
      outFactory: OutFactory,
      noteIdIndex: NoteIdIndex,
      eventEmitter: EventEmitter,
      lastVisitPairsCache: LastVisitPairsCache,
    ): VisitHistoryPersistenceLayer =
      VisitHistoryPersistenceLayerSynced(
        VisitHistoryPersistenceLayerUnsynced(
          visitHistoryFileLocator,
          outFactory,
          noteIdIndex,
          eventEmitter,
          lastVisitPairsCache,
        ),
      )
  }
}

private class VisitHistoryPersistenceLayerSynced(
  val unsynced: VisitHistoryPersistenceLayerUnsynced,
) : VisitHistoryPersistenceLayer {
  private val mutex = Mutex()
  override val haveAllVisitEventsBeenAttemptedToReadIn: Boolean
    get() = unsynced.haveAllVisitEventsBeenAttemptedToReadIn

  override suspend fun persistVisitPair(request: VisitPairWriteRequest) {
    mutex.withLock {
      unsynced.persistVisitPair(request)
    }
  }

  override suspend fun getAllVisitEventsForUser(vaults: List<Vault>): VisitPairsBundle {
    mutex.withLock {
      return unsynced.getAllVisitEventsForUser(vaults)
    }
  }

  override suspend fun readInLastVisitPairsForUserDuringInit(vaults: List<Vault>): Map<NoteId, VisitPair> {
    mutex.withLock {
      return unsynced.readInLastVisitPairsForUserDuringInit(vaults)
    }
  }
}

/** [Visit History](thorg://notes/8ibs0piy6rnlh33tewcgoby)
 *
 *  Lives underneath the [com.thorg.core.visitHistory.impl.VisitHistoryServiceImpl]
 *  */
private class VisitHistoryPersistenceLayerUnsynced(
  val visitHistoryFileLocator: VisitHistoryFileLocator,
  outFactory: OutFactory,
  private val noteIdIndex: NoteIdIndex,
  private val eventEmitter: EventEmitter,
  private val lastVisitPairsCache: LastVisitPairsCache,
) : VisitHistoryPersistenceLayer {
  private val out: Out = outFactory.getOutForClass(VisitHistoryServiceImpl::class)

  private val _haveAllVisitEventsBeenAttemptedToReadIn = atomic(false)

  override val haveAllVisitEventsBeenAttemptedToReadIn: Boolean
    get() = _haveAllVisitEventsBeenAttemptedToReadIn.value

  override suspend fun persistVisitPair(request: VisitPairWriteRequest) {
    val note = this.noteIdIndex.getByIdOrThrow(request.noteId)
    val visitFile = visitHistoryFileLocator.getVisitFile(note)

    // Write the visit pair to file
    visitFile.appendVisitPair(request.visitPair)

    out.info(
      "PERSISTED: visit pair to FILE.",
      Val(request.visitPair.compactSerialized(), ValType.VISIT_PAIR_COMPACTED),
      Val.noteId(request.noteId),
    )

    // Update in memory last visit pairs cache.
    lastVisitPairsCache.put(request.noteId, request.visitPair)

    // Now that our in memory cache is updated we can enqueue file modified event
    // which will trigger update of the state in the search index. FileModified events
    // are designed to handle duplicates so while it is a bit more processing to trigger
    // FileModified event just for an update in visit history it is seen as justified
    // simplification as of now. Additionally, with this approach we end up making sure
    // that the file contents are re-indexed if there were modifications that were
    // not caught by directory watcher (which has shown reliability concerns at higher
    // scale).
    //
    // Additionally, even if the file was deleted, and we UNFOCUS from the deleted file,
    // it is safe to send file modified emission on deleted file per handling in
    // the following edge case:
    // [Edge-Case: file-change-event-received-but-file-deleted-by-the-time-we-parse](thorg://notes/80acj1at1t8q3tgtm4zbg7g)1
    eventEmitter.enqueueEventForEmission(
      FileNotificationEvent(
        note.filePath,
        FileWatcherEventType.FileModified,
        extraDebugInfo = "originated-from-visit-history-pair",
      ),
      // If event system is closing, then we are getting this event on shutdown.
      // We already persisted the pair to the file, the event system is used to
      // update the search index. So it's ok for event system to ignore this event
      // if we are closing.
      ignoreIfClosing = true,
    )
  }

  override suspend fun getAllVisitEventsForUser(vaults: List<Vault>): VisitPairsBundle {
    val visitFilesByNoteId: Map<NoteId, VisitFilesForNote> =
      visitHistoryFileLocator.getVisitFilesByNoteId(vaults)

    // Now we need to read all the visit files and merge the pairs.
    val result =
      visitFilesByNoteId
        .map { (noteId, visitFilesForNoteId) ->
          val visitPairsPerFile =
            visitFilesForNoteId.files.map { visitFile -> visitFile.readAllVisitPairs() }

          // Merge the visit pairs from all files for this note id. The use case for having multiple
          // files even from one user for one note comes from users being able to create history
          // on different machines. And to avoid creating merge conflicts, we keep those files
          // separate per machine. See [$HOME/.thorg/s/.machine_id](thorg://notes/nd98vzou6xt7pyzv07ejnu5)
          val merged =
            MergeSorted.mergeSorted(
              visitPairsPerFile,
              { vp: VisitPair -> vp.focusTimestampMillis },
              // [Optimization Candidate](thorg://notes/p9ctz0lssyyt3rlrarzli0v), the timestamps
              // are always expected to be in order, so there is potentially an optimization opportunity
              // to avoid validation of the order on the input.
              true,
            )

          (noteId to merged)
        }.toMap()

    return VisitPairsBundle(pairsForNote = result)
  }

  override suspend fun readInLastVisitPairsForUserDuringInit(vaults: List<Vault>): Map<NoteId, VisitPair> {
    try {
      val pairs = this._readFromFileLastPairsForUserDuringInit(vaults)

      this.lastVisitPairsCache.replaceAll(pairs)

      return pairs
    } finally {
      _haveAllVisitEventsBeenAttemptedToReadIn.value = true
    }
  }

  @Suppress("FunctionName")
  private suspend fun _readFromFileLastPairsForUserDuringInit(vaults: List<Vault>): Map<NoteId, VisitPair> {
    // First get the file paths.
    val map: Map<NoteId, VisitFilesForNote> = visitHistoryFileLocator.getVisitFilesByNoteId(vaults)

    return map
      .mapNotNull { entry ->
        try {
          val pair = entry.value.getLastVisitPair()

          entry.key to pair
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          // Don't fail entire visit history processing if there is one malformed file.
          //
          // Instead, log a data error and continue.
          out.dataError(
            "failure_to_read_visit_history_for_single_note",
            Val(entry.key, ValType.NOTE_ID),
            Val(
              entry.value.files.map { it.file.absoluteNormalizedPathStr },
              ValType.LIST_OF_FILES,
              description = "visit-history-files-at-least-on-is-at-fault",
            ),
            e.toVal(),
          )

          null
        }
      }.toMap()
  }
}
