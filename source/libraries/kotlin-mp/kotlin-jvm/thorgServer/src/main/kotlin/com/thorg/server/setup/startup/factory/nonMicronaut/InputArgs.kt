package com.thorg.server.setup.startup.factory.nonMicronaut

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.file
import com.asgard.core.file.impl.filePath
import com.beust.jcommander.JCommander
import com.beust.jcommander.Parameter
import com.beust.jcommander.ParameterException
import com.thorg.core.data.config.backendConfig.ThorgBackendConfig
import java.io.ByteArrayOutputStream
import java.io.PrintStream

/** Parses raw arguments into [ThorgBackendConfig] */
object ArgsParser {
  fun parse(args: Array<String>): ThorgBackendConfig {
    val inputArgs: InputArgs = InputArgs()

    // Initialize JCommander and configure it to populate fields in 'this' instance
    val jCommanderInstance =
      JCommander
        .newBuilder()
        .addObject(inputArgs)
        .programName("thorgServer") // Sets the program name used in the usage message
        .build()

    try {
      // Parse the command-line arguments
      jCommanderInstance.parse(*args)
    } catch (e: ParameterException) {
      // JCommander throws ParameterException for parsing errors like missing required arguments,
      // unknown options, or type conversion errors.
      val usageMessage = getUsageString(jCommanderInstance)
      throw IllegalArgumentException("Error parsing command line arguments: ${e.message}\n\nUsage:\n$usageMessage", e)
    }

    // Validate that only one config option is specified
    val hasConfigJson = inputArgs.configJson.isNotEmpty()
    val hasConfigFile = inputArgs.configFile.isNotEmpty()

    if (hasConfigJson && hasConfigFile) {
      throw IllegalArgumentException("Cannot specify both --config-json and --config-file. Please use only one.")
    }

    if (!hasConfigJson && !hasConfigFile) {
      throw IllegalArgumentException(
        "Must specify either --config-json or --config-file. For more info see [running ThorgServerMain Locally (separate from VSCode)](thorg://notes/2xpo8hx1olr750ipyw6isst), [ThorgBackendConfig](thorg://notes/u45s77uohtumkv35k7wry1j)",
      )
    }

    // Parse JSON configuration using Jackson
    val thorgBackendConfig =
      if (hasConfigJson) {
        try {
          ThorgBackendConfig.fromJson(inputArgs.configJson)
        } catch (e: Exception) {
          throw IllegalArgumentException("Failed to parse JSON configuration from --config-json: ${e.message}", e)
        }
      } else {
        val configFile = file(inputArgs.configFile)
        if (!configFile.exists()) {
          throw IllegalArgumentException("Configuration file does not exist: \"${inputArgs.configFile}\"")
        }
        try {
          val configContent = configFile.readText()
          ThorgBackendConfig.fromJson(configContent)
        } catch (e: Exception) {
          throw IllegalArgumentException(
            "Failed to parse JSON configuration from file \"${inputArgs.configFile}\": ${e.message}",
            e,
          )
        }
      }

    val workspacePath = filePath(thorgBackendConfig.startup.workspacePath)
    if (!workspacePath.toDirectory().exists()) {
      throw IllegalArgumentException(
        "Provided workspace path is not a directory: \"$workspacePath\"",
      )
    }

    return thorgBackendConfig
  }

  private fun getUsageString(jCommanderInstance: JCommander): String {
    // Capture the usage output by temporarily redirecting System.out
    val originalOut = System.out
    val byteArrayOutputStream = ByteArrayOutputStream()
    val printStream = PrintStream(byteArrayOutputStream)

    try {
      System.setOut(printStream)
      jCommanderInstance.usage()
      printStream.flush()
      return byteArrayOutputStream.toString()
    } finally {
      System.setOut(originalOut)
    }
  }
}

/**
 * [InputArgs](thorg://notes/4wlykszfqsf4dvq4aibhqfe)
 *
 * Defines the input arguments, to be able to get [ThorgBackendConfig]
 * */
@AnchorPoint("anchor_point.Sc7d4giK3RcpVYbLMYG1oaLd")
class InputArgs {
  @Parameter(
    names = ["--config-json"],
    description = "JSON configuration as inline string containing all server configuration options.",
    required = false,
    order = 1,
  )
  var configJson: String = ""

  @Parameter(
    names = ["--config-file"],
    description = "Path to JSON file containing server configuration options.",
    required = false,
    order = 2,
  )
  var configFile: String = ""
}
