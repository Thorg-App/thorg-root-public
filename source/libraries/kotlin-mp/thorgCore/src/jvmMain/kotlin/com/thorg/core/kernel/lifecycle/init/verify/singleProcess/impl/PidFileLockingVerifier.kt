package com.thorg.core.kernel.lifecycle.init.verify.singleProcess.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.NoAutomatedTests
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.surface.AsgardFileLockAlreadyHeldException
import com.asgard.core.extensions.toVal
import com.asgard.core.file.lock.PidWritingProcessFileLock
import com.thorg.core.exception.PidFileAlreadyHeldByAnotherProcess
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.SingleProcessPerWorkspaceVerifier

/**
 * Verifies single process per workspace using a PID file lock.
 *
 * Acquires an OS-level file lock on the PID file and writes the current process ID.
 * If another process already holds the lock, throws [PidFileAlreadyHeldByAnotherProcess].
 */
@NoAutomatedTests("[Must Test by Starting Two Instances of Server In](thorg://notes/twvgxrtfh8wglsbyhxn95n9)")
@AnchorPoint("anchor_point.SrJQHlb36jzMUxyYrnfs2IEB.E")
class PidFileLockingVerifier(
  val pidWritingProcessFileLock: PidWritingProcessFileLock,
) : SingleProcessPerWorkspaceVerifier {
  override suspend fun verifyRecordSideEffects() {
    try {
      pidWritingProcessFileLock.acquire()
    } catch (e: AsgardFileLockAlreadyHeldException) {
      throw pidFileAlreadyHeldByAnotherProcess(e)
    }
  }

  override val hasVerified: Boolean get() = pidWritingProcessFileLock.isHeld

  private fun pidFileAlreadyHeldByAnotherProcess(e: AsgardFileLockAlreadyHeldException): PidFileAlreadyHeldByAnotherProcess =
    PidFileAlreadyHeldByAnotherProcess(
      MessageWithValues(
        "Another process is holding the lock file for this workspace. " +
          "This is not expected outside development. " +
          "Troubleshoot by finding the [server.port](https://notes.thorg.app/notes/b707frllp0tl4z1k4s03h2z) " +
          "and shutting down the lingering process: " +
          "[How to Find Out Who Is Listening on Port](https://notes.thorg.app/notes/b4tydli3rwwr1mvcg3ffe8o)",
        e.toVal(),
      ),
    )

  override suspend fun close() {
    pidWritingProcessFileLock.close()
  }
}
