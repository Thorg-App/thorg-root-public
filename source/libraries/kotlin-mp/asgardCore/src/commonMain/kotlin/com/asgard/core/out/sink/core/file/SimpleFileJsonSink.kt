package com.asgard.core.out.sink.core.file

import com.asgard.core.file.File
import com.asgard.core.out.*
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.sink.LogSink

enum class ExtraOutOptions {
  NONE,

  /** This is envisioned mostly for developer convenience when we are running
   *  an instance of the server in the console. During production builds we won't
   *  be able to see the console output. */
  OUTPUT_INFO_HIGHLIGHT_AND_ABOVE_TO_STDOUT,

  /** Output all content that we write to file to STDOUT */
  OUTPUT_EVERYTHING_TO_STDOUT,
}

/**
 * Non-rotating JSON output to a file.
 *
 * NOTE: when we transition to use channel/co-routine the channel reader that writes
 * to file will need to be on ITS own scope that is NOT a descendent of the top-coroutine
 * scope.
 *  */
class SimpleFileJsonSink(
  private val outFile: File,
) : LogSink {
  override suspend fun logImpl(outDataLine: OutDataLine) {
    // createParentDirectories=true such that if the file and directory structure was deleted
    // from under us, we won't throw exception but rather recreate the file and directories
    // and continue writing.
    outFile.appendText(
      outDataLine.toJson(),
      asNewLine = true,
      createParentDirectories = true,
    )
  }

  override suspend fun close() {
    // We expect the OS to flush its buffers to disk even if we exit the process.
    // (NOTE: this behavior in theory should work, has not been explicitly tested)
  }
}
