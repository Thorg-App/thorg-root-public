package com.thorg.core.index.fileChangeProcessor.data

import com.asgard.core.file.FilePath
import com.thorg.core.orchestration.events.data.EventSequenceNum
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import com.thorg.core.orchestration.events.data.IndexChangeRequestEvent
import kotlinx.serialization.Serializable

/**
 * Source of a staged entry.
 *
 * Currently only file watcher events are supported. This sealed interface
 * enables future extensibility (e.g., explicit index intent operations)
 * while providing exhaustive when expressions.
 */
@Serializable
sealed interface StagedEntrySource {
  val filePath: FilePath
  val sequenceNum: EventSequenceNum
  val intent: IndexIntent

  /** Entry originated from a file system watcher event. */
  data class FromFileWatcher(
    val event: FileNotificationEvent,
  ) : StagedEntrySource {
    override val filePath: FilePath get() = event.filePath
    override val sequenceNum: EventSequenceNum get() = event.eventSequenceNum
    override val intent: IndexIntent
      get() = if (event.isFilePresent()) IndexIntent.TO_INDEX else IndexIntent.TO_DEINDEX
  }

  /** Entry originated from an explicit index change request (not file watcher). */
  data class FromExplicitRequest(
    val event: IndexChangeRequestEvent,
  ) : StagedEntrySource {
    override val filePath: FilePath get() = event.filePath
    override val sequenceNum: EventSequenceNum get() = event.eventSequenceNum
    override val intent: IndexIntent get() = event.intent
  }
}
