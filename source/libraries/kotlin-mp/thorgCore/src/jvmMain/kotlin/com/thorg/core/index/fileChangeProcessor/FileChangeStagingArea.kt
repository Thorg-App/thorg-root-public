package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.NotThreadSafe
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.index.fileChangeProcessor.data.StagedEntry
import com.thorg.core.index.fileChangeProcessor.data.StagedEntrySource
import com.thorg.core.index.fileChangeProcessor.data.StagedResult
import com.thorg.core.index.fileChangeProcessor.data.toVal
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.collections.mutableMapOf

/**
 * [StagingArea](thorg://notes/8wft67zriyvxyg0668oy8qf)
 *
 * Staging area for events.
 ** */
@ThreadSafe
@AnchorPoint("anchor_point.3MgKxJRWUGgvlJBJ6ZnmSVk4")
interface FileChangeStagingArea {
  /**
   * Add a source entry to the staging area.
   *
   * If duplicate entries are added for the same file path, only the one with
   * higher sequence number will be retained.
   */
  suspend fun addSource(source: StagedEntrySource)

  /**
   * Add a file notification event to the staging area.
   *
   * Convenience method that wraps the event in [StagedEntrySource.FromFileWatcher]
   * and delegates to [addSource].
   *
   * If duplicate events are added for the same file path only the one with
   * higher [[FileChangeEvent.eventSequenceNum]] will be retained.
   */
  suspend fun add(event: FileNotificationEvent)

  /**
   * Flush out the results from the staging area.
   *
   * Getting the result & Clearing the staging area. */
  suspend fun flush(): StagedResult

  suspend fun isNotEmpty(): Boolean

  suspend fun isEmpty(): Boolean

  /** Creates a copy of the contents. */
  suspend fun toMap(): Map<String, StagedEntry>

  companion object {
    fun standard(
      outFactory: OutFactory,
      fileChangeOutstandingEventsCounter: FileChangeOutstandingEventsCounter,
    ): FileChangeStagingArea =
      FileChangeStagingAreaImpl(
        outFactory,
        fileChangeOutstandingEventsCounter,
      )
  }
}

// --------------------------------------------------------------------------------

@ThreadSafe
private class FileChangeStagingAreaImpl(
  outFactory: OutFactory,
  fileChangeOutstandingEventsCounter: FileChangeOutstandingEventsCounter,
) : FileChangeStagingArea {
  private val mutex = Mutex()
  private val unsynced = FileChangeStagingAreaImplUnsynced(outFactory, fileChangeOutstandingEventsCounter)

  override suspend fun addSource(source: StagedEntrySource) =
    mutex.withLock {
      unsynced.addSource(source)
    }

  override suspend fun add(event: FileNotificationEvent) =
    addSource(StagedEntrySource.FromFileWatcher(event))

  /**
   * Flush operation is going to require mutex acquisition of the staging area.
   * However, once we get the result out of this function the mutex is released
   * and the staging area is free to accept new events. */
  override suspend fun flush(): StagedResult =
    mutex.withLock {
      unsynced.flush()
    }

  override suspend fun isNotEmpty(): Boolean =
    mutex.withLock {
      unsynced.isNotEmpty()
    }

  override suspend fun isEmpty(): Boolean =
    mutex.withLock {
      unsynced.isEmpty()
    }

  override suspend fun toMap(): Map<String, StagedEntry> =
    mutex.withLock {
      unsynced.toMap()
    }
}

@NotThreadSafe
private class FileChangeStagingAreaImplUnsynced(
  outFactory: OutFactory,
  val fileChangeOutstandingEventsCounter: FileChangeOutstandingEventsCounter,
) : FileChangeStagingArea {
  private val out = outFactory.getOutForClass(FileChangeStagingAreaImplUnsynced::class)

  private val stagedPathToEntry = mutableMapOf<String, StagedEntry>()

  override suspend fun addSource(source: StagedEntrySource) {
    this.fileChangeOutstandingEventsCounter.eventAddedToStagingArea()

    val absoluteNormalizedPathStr = source.filePath.absoluteNormalizedPathStr

    val existingEntry = stagedPathToEntry[absoluteNormalizedPathStr]

    val newEntry = StagedEntry(source = source)

    if (existingEntry == null) {
      // No entry for this filePath; store new entry
      stagedPathToEntry[absoluteNormalizedPathStr] = newEntry
    } else {
      this.fileChangeOutstandingEventsCounter.eventDeduplicatedInStagingArea()

      // Determine whether new entry should replace existing entry.
      // WHY priority-based deduplication:
      // - Explicit requests (FromExplicitRequest) represent deliberate user/system intent (e.g., TO_DEINDEX).
      // - File watcher events (FromFileWatcher) are passive observations that may arrive late due to I/O delays.
      // - Without priority, a delayed file watcher event could override an explicit request:
      //   1. User emits TO_DEINDEX (seq N)
      //   2. File watcher emits FileModified (seq N+1) - delayed detection
      //   3. Sequence-only comparison would replace TO_DEINDEX with TO_INDEX
      // - By giving explicit requests priority, we honor deliberate intent over passive observations.
      //   **Albeit only within the window the staging area at this point.**
      //
      // I am presuming that such races will mostly occur during pragmatic testing. And in real world
      // there would be greater separation between explicit requests and destructive file changes.
      // As we will ask the user to wait for the kernel to settle prior to further doing changes
      // during the time when we are performing multi note operations that can take time.
      val shouldReplace = when {
        // WHY: Explicit request must NOT be replaced by file watcher event.
        // The explicit intent was deliberate; file watcher is just catching up.
        existingEntry.isExplicit && !newEntry.isExplicit -> false

        // WHY: File watcher event SHOULD be replaced by explicit request.
        // Explicit request represents newer, deliberate intent.
        !existingEntry.isExplicit && newEntry.isExplicit -> true

        // WHY: Same source type - fall back to sequence number (newer wins).
        else -> newEntry.sequenceNum > existingEntry.sequenceNum
      }

      if (shouldReplace) {
        out.debug("deduped__pre_existing_event_for_same_file") {
          listOf(existingEntry.toVal("pre_existing"))
        }
        stagedPathToEntry[absoluteNormalizedPathStr] = newEntry
      } else {
        out.debug("deduped__just_received_source") {
          listOf(newEntry.toVal("just_received"))
        }
      }
    }
  }

  override suspend fun add(event: FileNotificationEvent) =
    addSource(StagedEntrySource.FromFileWatcher(event))

  override suspend fun flush(): StagedResult {
    out.debug("flushing_staging_area") {
      listOf(
        Val(stagedPathToEntry.size, ValType.COUNT, "stagedPathToEntry.size"),
      )
    }

    // Partition by intent
    val (toIndex, toDeindex) = stagedPathToEntry.values.partition { it.intent == IndexIntent.TO_INDEX }

    // Clear after partitioning
    stagedPathToEntry.clear()

    return StagedResult(
      toDeindex = toDeindex,
      toIndex = toIndex,
    )
  }

  override suspend fun isNotEmpty(): Boolean = stagedPathToEntry.isNotEmpty()

  override suspend fun isEmpty(): Boolean = stagedPathToEntry.isEmpty()

  override suspend fun toMap(): Map<String, StagedEntry> = stagedPathToEntry.toMap()
}
