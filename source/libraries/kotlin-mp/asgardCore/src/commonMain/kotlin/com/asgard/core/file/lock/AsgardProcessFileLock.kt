package com.asgard.core.file.lock

import com.asgard.core.file.FilePath
import com.asgard.core.lifecycle.AsgardCloseable

/**
 * OS-level file lock abstraction for inter-process coordination.
 *
 * This lock is acquired at the process level using the underlying OS file locking
 * mechanism. It prevents multiple processes from holding the same lock simultaneously.
 *
 * **Note:** The lock file persists on disk after release. This is standard behavior
 * for file-based locks and allows lock reacquisition without file recreation overhead.
 *
 * Implements [AsgardCloseable] for automatic release on close.
 *
 */
interface AsgardProcessFileLock : AsgardCloseable {
  /** The file path used for the lock file. */
  val lockFilePath: FilePath

  /**
   * Attempts to acquire an exclusive lock on the lock file.
   *
   * @throws com.asgard.core.exception.surface.AsgardFileLockAlreadyHeldException if another process holds the lock
   */
  suspend fun acquire()

  /**
   * Releases the lock if held. Idempotent - safe to call multiple times.
   */
  suspend fun release()

  override suspend fun close() {
    release()
  }

  /**
   * Returns true if this instance currently holds the lock.
   */
  val isHeld: Boolean
}
