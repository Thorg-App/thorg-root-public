package com.thorg.core.orchestration.events.data

import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.FilePathAsStringSerializer
import com.asgard.core.file.impl.filePath
import com.asgard.core.file.watcher.FilePresence
import com.asgard.core.file.watcher.FileWatcherEventType
import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/** [[EventType.FileNotification]] */
@Serializable
data class FileNotificationEvent(
  @Serializable(with = FilePathAsStringSerializer::class)
  val filePath: FilePath,
  val updateType: FileWatcherEventType,
  val extraDebugInfo: String? = null,
) : Event(EventType.FileNotification) {
  val filePresence: FilePresence = updateType.filePresence

  constructor(
    filePath: String,
    updateType: FileWatcherEventType,
    extraDebugInfo: String? = null,
  ) : this(filePath(filePath), updateType, extraDebugInfo)

  fun isFilePresent(): Boolean {
    // Note: Using when on 2 value enum to make sure any new values added to the
    // enum are handled.
    return when (filePresence) {
      FilePresence.Present -> true
      FilePresence.NotPresent -> false
    }
  }

  fun copyForUpdatedFieldRevision(): FileNotificationEvent {
    return FileNotificationEvent(
      filePath,
      FileWatcherEventType.FileModified,
      extraDebugInfo = "revised_updated_field original=[${this}] ",
    )
  }

}
