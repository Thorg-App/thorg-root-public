package com.thorg.core.orchestration.upToDate

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.FilePath
import com.asgard.core.file.file
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import com.thorg.core.orchestration.file.FileReloadEventEnqueuer

class FileReloadEventEnqueuerImpl(
  private val eventEmitter: EventEmitter,
  outFactory: OutFactory,
) : FileReloadEventEnqueuer {
  private val out: Out = outFactory.getOutForClass(FileReloadEventEnqueuerImpl::class)

  override suspend fun enqueueReload(filePath: FilePath) {
    try {
      val file = file(filePath)
      val eventType =
        if (file.exists()) {
          FileWatcherEventType.FileModified
        } else {
          FileWatcherEventType.FileDeleted
        }

      out.debug("enqueuing_file_reload_event") {
        listOf(
          Val(filePath.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
          Val(eventType.name, ValType.STRING_USER_AGNOSTIC, "event_type"),
        )
      }

      eventEmitter.enqueueEventForEmission(
        FileNotificationEvent(
          filePath = filePath,
          updateType = eventType,
          extraDebugInfo = "triggered_by_enqueueReload",
        ),
      )
    } catch (e: Exception) {
      // Don't let reload failures break the calling code
      out.warn(
        "file_reload_enqueue_failed",
        Val(filePath.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
        Val(e),
      )
    }
  }
}
