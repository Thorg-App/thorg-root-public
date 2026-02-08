package com.thorg.devCli.internal.shell.dataFromCode

import com.asgard.core.file.File
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutFactory
import com.asgard.core.util.envDirectory
import com.asgardjvm.core.AsgardJson
import com.thorg.devCli.DevCliFactory

class ExposesDataFromCodeAsJson(
  outFactory: OutFactory = DevCliFactory.outFactory,
) {
  val out = outFactory.getOutForClass(ExposesDataFromCodeAsJson::class)

  /** @return touched files that we can potentially modify. */
  suspend fun go(): List<File> {
    out.info("Starting generation of data from code as json")

    // ${THORG_ROOT:?}/.data/generated/from_kotlin
    val destinationDir =
      envDirectory("THORG_ROOT")
        .resolveDirectory(".data")
        .resolveDirectory("generated")
        .resolveDirectory("from_kotlin")
        .verifyExists()

    return listOf(
      destinationDir
        .resolve("kotlin_log_levels.json")
        .writeText(LogLevel.entries.map { it.name }.toJson()),
      destinationDir
        .resolve("kotlin_log_levels_DATA_ERROR_and_above.json")
        .writeText(
          LogLevel.entries
            .filter { it.logLevelNumValue >= LogLevel.DATA_ERROR.logLevelNumValue }
            .map { it.name }
            .toJson(),
        ),
    )
  }
}

private fun <E> List<E>.toJson(): String {
  // Use asgard JSON to convert to JSON
  return AsgardJson.toJson(this)
}
