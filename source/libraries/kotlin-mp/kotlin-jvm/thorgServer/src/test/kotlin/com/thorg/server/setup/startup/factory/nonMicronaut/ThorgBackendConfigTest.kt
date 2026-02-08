package com.thorg.server.setup.startup.factory.nonMicronaut

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.LogLevel
import com.asgard.core.util.envDirectory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgardjvm.core.AsgardJson
import com.fasterxml.jackson.databind.node.ObjectNode
import com.thorg.core.data.config.backendConfig.ThorgBackendConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.system.measureTimeMillis

class ThorgBackendConfigTest :
  AsgardDescribeSpec({

    describe("ThorgBackendConfigTest") {
      it("should work with valid config") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val elapsed =
          measureTimeMillis {
            ThorgBackendConfig.fromJson(validConfig)
          }
      }

      it("Should fail when extra field is added") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val node = AsgardJson.OBJECT_MAPPER.readTree(validConfig) as ObjectNode

        (node.get("startup") as ObjectNode)
          .put("someExtraFieldThatShouldNotBeThere", "someValueThatShouldNotBeThere")

        val jsonWithExtraField = node.toString()

        shouldThrow<Exception> {
          ThorgBackendConfig.fromJson(jsonWithExtraField)
        }
      }

      it("Should fail when required field is missing") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val node = AsgardJson.OBJECT_MAPPER.readTree(validConfig) as ObjectNode

        (node.get("startup") as ObjectNode)
          .remove("machineName")

        val jsonConfigWithValRemoved = node.toString()

        shouldThrow<Exception> {
          ThorgBackendConfig.fromJson(jsonConfigWithValRemoved)
        }
      }

      it("Should parse config with disableFileWatcher set to true") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val node = AsgardJson.OBJECT_MAPPER.readTree(validConfig) as ObjectNode
        val devOptions = AsgardJson.OBJECT_MAPPER.createObjectNode()
        devOptions.put("disableFileWatcher", true)
        node.set<ObjectNode>("devOptions", devOptions)

        val jsonWithDisableFileWatcher = node.toString()

        val config = ThorgBackendConfig.fromJson(jsonWithDisableFileWatcher)
        assert(config.devOptions.disableFileWatcher)
      }

      it("Should parse config with disableFileWatcher set to false") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val node = AsgardJson.OBJECT_MAPPER.readTree(validConfig) as ObjectNode
        val devOptions = AsgardJson.OBJECT_MAPPER.createObjectNode()
        devOptions.put("disableFileWatcher", false)
        node.set<ObjectNode>("devOptions", devOptions)

        val jsonWithDisableFileWatcher = node.toString()

        val config = ThorgBackendConfig.fromJson(jsonWithDisableFileWatcher)
        assert(!config.devOptions.disableFileWatcher)
      }

      it("Should default to false when disableFileWatcher field is not present") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        // Config doesn't have devOptions section, so it should use defaults
        val config = ThorgBackendConfig.fromJson(validConfig)
        assert(!config.devOptions.disableFileWatcher)
      }

      it("Should default to false when devOptions is present but disableFileWatcher is omitted") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val node = AsgardJson.OBJECT_MAPPER.readTree(validConfig) as ObjectNode
        val devOptions = AsgardJson.OBJECT_MAPPER.createObjectNode()
        // Don't set disableFileWatcher - it should use default
        node.set<ObjectNode>("devOptions", devOptions)

        val jsonWithDevOptions = node.toString()

        val config = ThorgBackendConfig.fromJson(jsonWithDevOptions)
        assert(!config.devOptions.disableFileWatcher)
      }
    }

    describe("visit config section") {
      it("SHOULD parse config with autoUnfocusTtlMillis") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val config = ThorgBackendConfig.fromJson(validConfig)

        config.visit.autoUnfocusTtlMillis shouldBe 180000
      }

      it("SHOULD fail when autoUnfocusTtlMillis field is missing") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val node = AsgardJson.OBJECT_MAPPER.readTree(validConfig) as ObjectNode
        (node.get("visit") as ObjectNode).remove("autoUnfocusTtlMillis")

        val jsonWithMissingField = node.toString()

        shouldThrow<Exception> {
          ThorgBackendConfig.fromJson(jsonWithMissingField)
        }
      }

      it("SHOULD fail when autoUnfocusTtlMillis is negative") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val node = AsgardJson.OBJECT_MAPPER.readTree(validConfig) as ObjectNode
        (node.get("visit") as ObjectNode).put("autoUnfocusTtlMillis", -1)

        val jsonWithNegativeValue = node.toString()

        shouldThrow<Exception> {
          ThorgBackendConfig.fromJson(jsonWithNegativeValue)
        }
      }

      it("SHOULD accept autoUnfocusTtlMillis of 0") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val node = AsgardJson.OBJECT_MAPPER.readTree(validConfig) as ObjectNode
        (node.get("visit") as ObjectNode).put("autoUnfocusTtlMillis", 0)

        val jsonWithZero = node.toString()

        val config = ThorgBackendConfig.fromJson(jsonWithZero)
        config.visit.autoUnfocusTtlMillis shouldBe 0
      }

      it("SHOULD accept large autoUnfocusTtlMillis values") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val node = AsgardJson.OBJECT_MAPPER.readTree(validConfig) as ObjectNode
        (node.get("visit") as ObjectNode).put("autoUnfocusTtlMillis", 3600000) // 1 hour

        val jsonWithLargeValue = node.toString()

        val config = ThorgBackendConfig.fromJson(jsonWithLargeValue)
        config.visit.autoUnfocusTtlMillis shouldBe 3600000
      }
    }

    describe("advancedConfig section") {
      it("SHOULD parse all valid LogLevel values") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        // Test ALL 10 LogLevel enum values
        val logLevels =
          listOf(
            "TRACE",
            "DEBUG",
            "INFO_CHATTER",
            "INFO_VERBOSE",
            "INFO",
            "INFO_HIGHLIGHT",
            "DATA_ERROR",
            "WARN",
            "ERROR",
            "FATAL",
          )

        logLevels.forEach { level ->
          val jsonWithLevel =
            validConfig.replace(
              """"logLevel": "INFO"""",
              """"logLevel": "$level"""",
            )

          val config = ThorgBackendConfig.fromJson(jsonWithLevel)
          config.advancedConfig.logLevel shouldBe LogLevel.valueOf(level)
        }
      }

      it("SHOULD fail when advancedConfig section is missing") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val node = AsgardJson.OBJECT_MAPPER.readTree(validConfig) as ObjectNode
        node.remove("advancedConfig")

        val jsonWithoutAdvancedConfig = node.toString()

        shouldThrow<Exception> {
          ThorgBackendConfig.fromJson(jsonWithoutAdvancedConfig)
        }
      }

      it("SHOULD fail when logLevel field is missing") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val node = AsgardJson.OBJECT_MAPPER.readTree(validConfig) as ObjectNode
        val advancedConfig = AsgardJson.OBJECT_MAPPER.createObjectNode()
        // Don't set logLevel - it should fail
        node.set<ObjectNode>("advancedConfig", advancedConfig)

        val jsonWithoutLogLevel = node.toString()

        shouldThrow<Exception> {
          ThorgBackendConfig.fromJson(jsonWithoutLogLevel)
        }
      }

      it("SHOULD fail when logLevel value is invalid") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val jsonWithInvalidLevel =
          validConfig.replace(
            """"logLevel": "INFO"""",
            """"logLevel": "INVALID_LEVEL"""",
          )

        shouldThrow<Exception> {
          ThorgBackendConfig.fromJson(jsonWithInvalidLevel)
        }
      }

      it("SHOULD provide configured log level in parsed config") {
        val validConfig = getValidThorgBackendConfigJsonForTest()

        val config = ThorgBackendConfig.fromJson(validConfig)

        config.advancedConfig.logLevel shouldBe LogLevel.INFO
      }
    }
  })

/**
 * Valid configuration should be right next to this test file with the name
 * thorg-backend-config-valid.json. (This function is referenced from
 * [THORG_SERVER_DEV_CONFIG_FILE](thorg://notes/cd8oejuuqgxgmz1vp1hlj8d))
 * */
@AnchorPoint("anchor_point.AmKicLjjON7q7c72rAE9X2w5")
fun getValidThorgBackendConfigJsonForTest(): String =
  envDirectory("THORG_KOTLIN_MP_ROOT")
    .resolveDirectory("kotlin-jvm")
    .resolveDirectory("thorgServer")
    .resolveDirectory("src")
    .resolveDirectory("test")
    .resolveDirectory("kotlin")
    .resolveDirectory("com")
    .resolveDirectory("thorg")
    .resolveDirectory("server")
    .resolveDirectory("setup")
    .resolveDirectory("startup")
    .resolveDirectory("factory")
    .resolveDirectory("nonMicronaut")
    .resolve("thorg-backend-config-valid.json")
    .readText()
