package com.thorg.core.index.fileChangeProcessor.data

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.FilePath
import com.thorg.core.orchestration.events.data.EventSequenceNum
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import kotlinx.serialization.Serializable

/**
 * Represents a staged entry awaiting index processing.
 *
 * Wraps a [StagedEntrySource] and provides convenient accessors.
 */
@Serializable
data class StagedEntry(
  val source: StagedEntrySource,
) {
  val filePath: FilePath get() = source.filePath
  val sequenceNum: EventSequenceNum get() = source.sequenceNum
  val intent: IndexIntent get() = source.intent

  val isExplicit: Boolean get() = source is StagedEntrySource.FromExplicitRequest

  /** Returns the file notification event if source is [StagedEntrySource.FromFileWatcher]. */
  fun fileNotificationEventOrNull(): FileNotificationEvent? =
    (source as? StagedEntrySource.FromFileWatcher)?.event

  /** Returns the file notification event, throwing if source is not [StagedEntrySource.FromFileWatcher]. */
  fun requireFileNotificationEvent(): FileNotificationEvent =
    fileNotificationEventOrNull()
      ?: error("StagedEntry source is not FromFileWatcher: $source")

  /**
   * Creates a copy with updated file revision for front matter update scenarios.
   *
   * For [StagedEntrySource.FromFileWatcher] sources, this delegates to the underlying
   * event's copy logic. For [StagedEntrySource.FromExplicitRequest] sources, returns
   * unchanged since explicit requests already have deliberate intent and don't need
   * front matter revision logic.
   */
  fun copyWithUpdatedFileRevision(): StagedEntry {
    return when (val src = source) {
      is StagedEntrySource.FromFileWatcher -> StagedEntry(
        source = StagedEntrySource.FromFileWatcher(
          src.event.copyForUpdatedFieldRevision()
        )
      )
      is StagedEntrySource.FromExplicitRequest -> {
        // Explicit requests already have deliberate intent; return unchanged.
        // This maintains the same semantics for front matter update scenarios.
        this
      }
    }
  }
}

fun StagedEntry.toVal(description: String? = null): Val =
  Val(this, ValType.STAGED_ENTRY, description)
