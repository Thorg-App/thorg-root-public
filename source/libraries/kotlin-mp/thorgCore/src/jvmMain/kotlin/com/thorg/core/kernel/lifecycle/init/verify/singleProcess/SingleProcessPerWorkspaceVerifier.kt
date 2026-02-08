package com.thorg.core.kernel.lifecycle.init.verify.singleProcess

import com.asgard.core.lifecycle.AsgardCloseable

/**
 * Verifies that there is only a single process per workspace.
 *
 * This is critical for protecting shared resources like the Lucene index
 * from concurrent access by multiple processes.
 */
interface SingleProcessPerWorkspaceVerifier : AsgardCloseable {
  /**
   * Verifies single process constraint and records side effects (e.g., acquires lock, writes PID).
   *
   * @throws com.thorg.core.exception.PidFileAlreadyHeldByAnotherProcess if another process is already running
   */
  suspend fun verifyRecordSideEffects()

  /** Returns true if verification has been successfully performed. */
  val hasVerified: Boolean
}

/**
 * No-op implementation for testing. Always reports as verified.
 */
class NoOpSingleProcessPerWorkspaceVerifier : SingleProcessPerWorkspaceVerifier {
  override suspend fun verifyRecordSideEffects() {}

  override val hasVerified: Boolean get() = true

  override suspend fun close() {}

  companion object {
    val INSTANCE: SingleProcessPerWorkspaceVerifier = NoOpSingleProcessPerWorkspaceVerifier()
  }
}
