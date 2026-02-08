package com.thorg.core.orchestration.file

import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath

/**
 * Enqueues file reload events to ensure up-to-date file content.
 *
 * Useful when OS file modification events might be missed (e.g., system overload).
 * Checks file existence and enqueues appropriate FileNotificationEvent.
 */
interface FileReloadEventEnqueuer {
  /**
   * Enqueues a file reload event for the given file path.
   *
   * - If file exists → enqueues FileModified event
   * - If file does not exist → enqueues FileDeleted event
   *
   * This operation does NOT await event processing - it only enqueues.
   *
   * @param filePath Path to the file to reload
   */
  suspend fun enqueueReload(filePath: FilePath)

  /**
   * Convenience overload accepting String path.
   */
  suspend fun enqueueReload(filePath: String) = enqueueReload(filePath(filePath))
}
