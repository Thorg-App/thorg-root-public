package com.thorg.core.data.environment.directories.file

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.out.OutFactory
import com.thorg.core.data.environment.directories.file.exception.PortMarkException
import com.thorg.core.data.environment.directories.server.DirectoryServerInstance
import kotlinx.coroutines.CancellationException

/**
 * [server.port (Holds port number of Running Thorg Server)](thorg://notes/b707frllp0tl4z1k4s03h2z)
 * */
@AnchorPoint("anchor_point.hhJRhRAZM7nuKJogKXY2FagA.E")
class PortFile(
  parent: DirectoryServerInstance,
  outFactory: OutFactory,
) {
  val out = outFactory.getOutForClass(PortFile::class)

  /**
   * !DUPLICATION!: Note the resolution of location of this file will be duplicated in
   * Typescript land, update the referenced note documentation if modifying this server
   * port and adjust resolution in Typescript (search from doc note). */
  val rawFile = parent.resolve("server.port")
  val path: FilePath = rawFile.path

  fun exists(): Boolean = rawFile.exists()

  fun asVal(): Val = Val(this.path, ValType.FILE_PATH_TYPED, "port-file-path")

  fun delete(): File = rawFile.delete()

  suspend fun markPort(actualPort: Long) {
    val portVal = Val(actualPort, ValType.PORT_AS_LONG, "actual_server_port")

    try {
      out.info("Attempting to mark server port in file", portVal, this.asVal())
      // Ensure the directory exists before writing
      createParentDirectories()

      // Write the port number
      write(actualPort)

      out.info("Successfully marked server port in file", portVal, this.asVal())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw PortMarkException(
        "Failed to mark server port in file",
        Val(e),
        portVal,
        this.asVal(),
      )
    }
  }

  private fun createParentDirectories() = rawFile.createParentDirectories()

  private fun write(currentPort: Long): File = rawFile.writeText(currentPort.toString())
}
