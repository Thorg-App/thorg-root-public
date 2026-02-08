package com.asgard.core.out.impl.dev_only

import com.asgard.core.extensions.isAlphanumericAllowUnderscoreDash
import com.asgard.core.file.Directory
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.util.verify

/**
 * [RecentValueToFileLogger](thorg://notes/ti0hyhpbe5mlw5ow4tm7k04)
 *
 * Logs the most recent value to a file using the description of the logging message as
 * the file name. Currently only descriptions without spaces are envisioned to be logged.
 * Our Values shouldn't be in the description hence this should work as a debugging aid.
 *
 * This class is not envisioned to be turned on in production. As we should be able to get
 * all the information from logs with more parsing of those logs. But for being able to
 * understand the current state quick by going to different files this should be quite helpful.
 *
 * Prompting use case: understand the different results we are getting from primary and
 * secondary query.
 * */
class RecentValueToFileLogger(
  val directoryForLatestFiles: Directory,
) : OutConsumer {
  init {
    verify(
      directoryForLatestFiles.absoluteNormalizedPathStr.contains(".thorg"),
      "Sanity check to have .thorg in directory name so we don't blow away some other directory by mistake.",
    )

    if (directoryForLatestFiles.exists()) {
      directoryForLatestFiles.deleteRecursively()
    }

    if (!directoryForLatestFiles.exists()) {
      directoryForLatestFiles.mkdirs()
    }
  }

  override suspend fun consume(outDataLine: OutDataLine) {
    // Only process messages to latest that are alphanumeric as we will use message
    // as the file name.
    if (outDataLine.message.isAlphanumericAllowUnderscoreDash()) {
      directoryForLatestFiles.resolve("${outDataLine.message}.json").writeText(
        outDataLine.toJson(),
      )
    }
  }
}
