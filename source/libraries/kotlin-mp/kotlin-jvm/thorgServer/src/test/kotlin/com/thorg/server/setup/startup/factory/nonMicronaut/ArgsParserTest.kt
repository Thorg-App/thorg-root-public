package com.thorg.server.setup.startup.factory.nonMicronaut

import com.asgard.core.file.FileExtension
import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.LogLevel
import com.asgard.core.out.sink.core.file.ExtraOutOptions
import com.asgard.core.testTools.tmpTestDir
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.file.iDontExist
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.thorg.core.data.config.backendConfig.ThorgBackendConfig
import com.thorg.core.data.config.backendConfig.section.AdvancedConfig
import com.thorg.core.data.config.backendConfig.section.DevOptionsConfig
import com.thorg.core.data.config.backendConfig.section.StartupConfig
import com.thorg.core.data.config.backendConfig.section.VisitConfig
import com.thorg.core.data.core.MachineName
import com.thorg.core.data.core.ThorgUsername
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

private val objectMapper = jacksonObjectMapper()

class ArgsParserTest :
  AsgardDescribeSpec({

    describe("ArgsParser with JSON configuration") {

      it("WHEN config-json is provided with valid config THEN parse it.") {
        val actualDir = tmpTestDir().mkdirs()

        val serverConfig = validConfig()

        val configJson = objectMapper.writeValueAsString(serverConfig)

        val parsed =
          ArgsParser.parse(
            arrayOf(
              "--config-json",
              configJson,
            ),
          )

        ThorgUsername(parsed.startup.thorgUsername) shouldBe ThorgUsername("your-username")
        MachineName(parsed.startup.machineName) shouldBe MachineName("machine-1")
        parsed.visit.minVisitationTimeMillis shouldBe 3000L
        parsed.devOptions.extraOutOptions shouldBe ExtraOutOptions.NONE
      }

      it("WHEN config-file is provided with valid configuration THEN parse it") {
        val actualDir = tmpTestDir().mkdirs()
        val configFile = tmpTestDir().resolve("config.json")

        val thorgBackendConfig =
          ThorgBackendConfig(
            startup =
              StartupConfig(
                workspacePath = actualDir.absoluteNormalizedPathStr,
                thorgUsername = "user-val-2",
                machineName = "machine-2",
              ),
            visit =
              VisitConfig(
                minVisitationTimeMillis = 5000,
                autoUnfocusTtlMillis = 180_000,
              ),
            devOptions =
              DevOptionsConfig(
                extraOutOptions = ExtraOutOptions.OUTPUT_INFO_HIGHLIGHT_AND_ABOVE_TO_STDOUT,
              ),
            advancedConfig =
              AdvancedConfig(
                logLevel = LogLevel.INFO,
              ),
          )

        val objectMapper = jacksonObjectMapper()
        val configJson = objectMapper.writeValueAsString(thorgBackendConfig)
        configFile.writeText(configJson)

        val parsed =
          ArgsParser.parse(
            arrayOf(
              "--config-file",
              configFile.absoluteNormalizedPathStr,
            ),
          )

        filePath(parsed.startup.workspacePath) shouldBe actualDir.path
        ThorgUsername(parsed.startup.thorgUsername) shouldBe ThorgUsername("user-val-2")
        MachineName(parsed.startup.machineName) shouldBe MachineName("machine-2")
        parsed.visit.minVisitationTimeMillis shouldBe 5000L
        parsed.devOptions.extraOutOptions shouldBe ExtraOutOptions.OUTPUT_INFO_HIGHLIGHT_AND_ABOVE_TO_STDOUT
      }

      it("WHEN config-json uses default values THEN parse with defaults") {
        val actualDir = tmpTestDir().mkdirs()

        val thorgBackendConfig =
          ThorgBackendConfig(
            startup =
              StartupConfig(
                workspacePath = actualDir.absoluteNormalizedPathStr,
                thorgUsername = "user-val-3",
                machineName = "machine-3",
              ),
            visit =
              VisitConfig(
                minVisitationTimeMillis = 3000,
                autoUnfocusTtlMillis = 180_000,
              ),
            advancedConfig =
              AdvancedConfig(
                logLevel = LogLevel.INFO,
              ),
          )

        val objectMapper = jacksonObjectMapper()
        val configJson = objectMapper.writeValueAsString(thorgBackendConfig)

        val parsed =
          ArgsParser.parse(
            arrayOf(
              "--config-json",
              configJson,
            ),
          )

        parsed.visit.minVisitationTimeMillis shouldBe 3000
        parsed.devOptions.extraOutOptions shouldBe ExtraOutOptions.NONE
      }

      it("WHEN both config-json and config-file are specified THEN throw") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ArgsParser.parse(
              arrayOf(
                "--config-json",
                "{}",
                "--config-file",
                "some-file.json",
              ),
            )
          }

        exception.message shouldContain "Cannot specify both --config-json and --config-file"
      }

      it("WHEN neither config option is specified THEN throw") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ArgsParser.parse(arrayOf())
          }

        exception.message shouldContain "Must specify either --config-json or --config-file"
      }

      it("WHEN workspace does not exist THEN throw") {
        val thorgBackendConfig =
          ThorgBackendConfig(
            startup =
              StartupConfig(
                workspacePath = FilePath.iDontExist().absoluteNormalizedPathStr,
                thorgUsername = "user-val-1",
                machineName = "machine-1",
              ),
            visit =
              VisitConfig(
                minVisitationTimeMillis = 3000,
                autoUnfocusTtlMillis = 180_000,
              ),
            advancedConfig =
              AdvancedConfig(
                logLevel = LogLevel.INFO,
              ),
          )

        val objectMapper = jacksonObjectMapper()
        val configJson = objectMapper.writeValueAsString(thorgBackendConfig)

        val exception =
          shouldThrow<IllegalArgumentException> {
            ArgsParser.parse(
              arrayOf(
                "--config-json",
                configJson,
              ),
            )
          }

        exception.message shouldContain "is not a directory"
      }

      it("WHEN config-file does not exist THEN throw") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ArgsParser.parse(
              arrayOf(
                "--config-file",
                FilePath.iDontExist(FileExtension.JSON).absoluteNormalizedPathStr,
              ),
            )
          }

        exception.message shouldContain "Configuration file does not exist"
      }

      it("WHEN config-json is invalid JSON THEN throw") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ArgsParser.parse(
              arrayOf(
                "--config-json",
                "invalid json content",
              ),
            )
          }

        exception.message shouldContain "Failed to parse JSON configuration from --config-json"
      }

      it("WHEN config-file contains invalid JSON THEN throw") {
        val configFile = tmpTestDir().resolve("invalid-config.json")
        configFile.writeText("invalid json content")

        val exception =
          shouldThrow<IllegalArgumentException> {
            ArgsParser.parse(
              arrayOf(
                "--config-file",
                configFile.absoluteNormalizedPathStr,
              ),
            )
          }

        exception.message shouldContain "Failed to parse JSON configuration from file"
      }
    }
  })

private fun validJsonSettingObject(): ObjectNode {
  val jsonObj =
    objectMapper.readTree(
      validConfig().toJson(),
    ) as ObjectNode
  return jsonObj
}

private fun validConfig(): ThorgBackendConfig = ThorgBackendConfig.fromJson(getValidThorgBackendConfigJsonForTest())
