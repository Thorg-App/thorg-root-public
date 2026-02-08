package com.thorg.core.data.environment.directories.file

import com.asgard.core.file.File
import com.thorg.core.data.environment.directories.server.DirectoryServerInstance

/**
 * Represents the PID file for a server instance.
 *
 * The actual PID writing is handled by [com.asgard.core.file.lock.PidWritingProcessFileLock]
 * which writes through the same FileChannel that holds the lock (required for POSIX/fcntl compatibility).
 */
class PidFile(
  val file: File,
) {
  constructor(directoryServerInstance: DirectoryServerInstance) : this(
    directoryServerInstance.resolve("server.pid"),
  )
}
