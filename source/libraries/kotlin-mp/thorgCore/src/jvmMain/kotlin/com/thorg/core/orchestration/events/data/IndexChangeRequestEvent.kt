package com.thorg.core.orchestration.events.data

import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.FilePathAsStringSerializer
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/**
 * Event for explicit index/de-index requests.
 *
 * Unlike [FileNotificationEvent], this event does not require file changes on disk.
 * It allows callers to explicitly request indexing or de-indexing of a specific file.
 *
 * Use cases:
 * - Re-indexing a file after external changes not detected by file watcher
 * - Explicitly removing a file from the index
 * - Testing and debugging index operations
 */
@Serializable
data class IndexChangeRequestEvent(
  @Serializable(with = FilePathAsStringSerializer::class)
  val filePath: FilePath,
  val intent: IndexIntent,
  val extraDebugInfo: String? = null,
) : Event(EventType.IndexChangeRequest)
