package com.thorg.server.setup.startup.portMarking

import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.data.environment.directories.file.PortFile

/**
 * Responsible for marking the actual port the server started on by writing it
 * to the designated port file. This should typically happen *after* the server
 * has successfully bound to the port.
 *
 * @param portFile The PortFile instance used to interact with the 'server.port' file.
 * @param outFactory Factory for creating structured loggers.
 */
class PortMarker(
  private val portFile: PortFile,
  outFactory: OutFactory,
) : AsgardCloseable {
  private val out: Out = outFactory.getOutForClass(PortMarker::class)
  private var wasMarked = false

  /**
   * Writes the given port number to the port file.
   * Creates parent directories if they don't exist.
   *
   * @param actualPort The port number the server successfully started on.
   */
  suspend fun markPort(actualPort: Long) {
    portFile.markPort(actualPort)
    wasMarked = true
  }

  suspend fun cleanup() {
    // We only want to delete the port file if we successfully marked it.
    //
    // We do not want to delete port files of another server that is running in the case
    // that we weren't the ones marking the port file.
    if (wasMarked) {
      out.info("Cleaning up port file", portFile.asVal())
      portFile.delete()
    } else {
      out.info("Not cleaning up port file as it was NOT marked by this instance.", portFile.asVal())
    }
  }

  override suspend fun close() {
    cleanup()
  }
}
