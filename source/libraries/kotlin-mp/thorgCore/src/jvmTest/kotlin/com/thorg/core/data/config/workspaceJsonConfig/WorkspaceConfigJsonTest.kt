package com.thorg.core.data.config.workspaceJsonConfig

import com.asgard.core.file.impl.filePath
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import kotlinx.coroutines.runBlocking
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.nio.file.Files

class WorkspaceConfigJsonTest : AsgardDescribeSpec({

  describe("WorkspaceConfigJson") {

    describe("read") {

      it("should successfully read a valid workspace config file") {
        // GIVEN a valid workspace config file
        val tempFile = Files.createTempFile("workspace_config_test", ".json")
        val validJson = """
          {
            "_doc_format__thorg_doc_do_not_edit": "Keys ending in __thorg_doc_do_not_edit describe their sibling key",
            "_top_level__thorg_doc_do_not_edit": "Configuration of Thorg Workspace",
            "vaults": {
              "notes": {},
              "projects/work": {}
            },
            "vaults__thorg_doc_do_not_edit": "Defines vaults used by thorg workspace"
          }
        """.trimIndent()
        Files.writeString(tempFile, validJson)

        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        // WHEN reading the config
        val config = runBlocking { configJson.read() }

        // THEN the config should be parsed correctly
        config.vaults.size shouldBe 2
        config.vaults.containsKey("notes") shouldBe true
        config.vaults.containsKey("projects/work") shouldBe true

        Files.deleteIfExists(tempFile)
      }

      it("should throw exception when file contains invalid JSON") {
        // GIVEN a file with invalid JSON
        val tempFile = Files.createTempFile("workspace_config_invalid", ".json")
        Files.writeString(tempFile, "{ invalid json }")

        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        // WHEN reading the config
        // THEN it should throw WorkspaceConfigException
        val exception = shouldThrow<WorkspaceConfigException> {
          runBlocking { configJson.read() }
        }
        exception.message shouldContain "Failed to parse"

        Files.deleteIfExists(tempFile)
      }

      it("should throw exception when JSON is not an object") {
        // GIVEN a file with JSON array instead of object
        val tempFile = Files.createTempFile("workspace_config_array", ".json")
        Files.writeString(tempFile, "[]")

        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        // WHEN reading the config
        // THEN it should throw WorkspaceConfigException
        val exception = shouldThrow<WorkspaceConfigException> {
          runBlocking { configJson.read() }
        }
        exception.message shouldContain "must contain a JSON object"

        Files.deleteIfExists(tempFile)
      }

      it("should successfully read config when top-level doc field is missing") {
        // GIVEN a file missing top-level doc field
        val tempFile = Files.createTempFile("workspace_config_no_doc", ".json")
        val jsonWithoutDoc = """
          {
            "_doc_format__thorg_doc_do_not_edit": "Keys ending in __thorg_doc_do_not_edit describe their sibling key",
            "vaults": {
              "notes": {}
            },
            "vaults__thorg_doc_do_not_edit": "Defines vaults"
          }
        """.trimIndent()
        Files.writeString(tempFile, jsonWithoutDoc)

        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        // WHEN reading the config
        val config = runBlocking { configJson.read() }

        // THEN the config should be parsed correctly (doc fields are optional)
        config.vaults.size shouldBe 1
        config.vaults.containsKey("notes") shouldBe true

        Files.deleteIfExists(tempFile)
      }

      it("should throw exception when vaults field is missing") {
        // GIVEN a file missing vaults field
        val tempFile = Files.createTempFile("workspace_config_no_vaults", ".json")
        val jsonWithoutVaults = """
          {
            "_doc_format__thorg_doc_do_not_edit": "Keys ending in __thorg_doc_do_not_edit describe their sibling key",
            "_top_level__thorg_doc_do_not_edit": "Configuration of Thorg Workspace"
          }
        """.trimIndent()
        Files.writeString(tempFile, jsonWithoutVaults)

        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        // WHEN reading the config
        // THEN it should throw WorkspaceConfigException
        val exception = shouldThrow<WorkspaceConfigException> {
          runBlocking { configJson.read() }
        }
        exception.message shouldContain "Missing required field [vaults]"

        Files.deleteIfExists(tempFile)
      }

      it("should successfully read config when vaults doc field is missing") {
        // GIVEN a file missing vaults doc field
        val tempFile = Files.createTempFile("workspace_config_no_vaults_doc", ".json")
        val jsonWithoutVaultsDoc = """
          {
            "_doc_format__thorg_doc_do_not_edit": "Keys ending in __thorg_doc_do_not_edit describe their sibling key",
            "_top_level__thorg_doc_do_not_edit": "Configuration of Thorg Workspace",
            "vaults": {
              "notes": {}
            }
          }
        """.trimIndent()
        Files.writeString(tempFile, jsonWithoutVaultsDoc)

        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        // WHEN reading the config
        val config = runBlocking { configJson.read() }

        // THEN the config should be parsed correctly (doc fields are optional)
        config.vaults.size shouldBe 1
        config.vaults.containsKey("notes") shouldBe true

        Files.deleteIfExists(tempFile)
      }

      it("should successfully read config when doc format field is missing") {
        // GIVEN a file missing doc format field
        val tempFile = Files.createTempFile("workspace_config_no_doc_format", ".json")
        val jsonWithoutDocFormat = """
          {
            "_top_level__thorg_doc_do_not_edit": "Configuration of Thorg Workspace",
            "vaults": {
              "notes": {}
            },
            "vaults__thorg_doc_do_not_edit": "Defines vaults"
          }
        """.trimIndent()
        Files.writeString(tempFile, jsonWithoutDocFormat)

        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        // WHEN reading the config
        val config = runBlocking { configJson.read() }

        // THEN the config should be parsed correctly (doc fields are optional)
        config.vaults.size shouldBe 1
        config.vaults.containsKey("notes") shouldBe true

        Files.deleteIfExists(tempFile)
      }

      it("should successfully read minimal config with only data fields (no doc fields)") {
        // GIVEN a minimal file with only the required data field
        val tempFile = Files.createTempFile("workspace_config_minimal", ".json")
        val minimalJson = """
          {
            "vaults": {
              "notes": {},
              "projects/work": {}
            }
          }
        """.trimIndent()
        Files.writeString(tempFile, minimalJson)

        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        // WHEN reading the config
        val config = runBlocking { configJson.read() }

        // THEN the config should be parsed correctly
        config.vaults.size shouldBe 2
        config.vaults.containsKey("notes") shouldBe true
        config.vaults.containsKey("projects/work") shouldBe true

        Files.deleteIfExists(tempFile)
      }
    }

    describe("write") {

      it("should write a valid workspace config file") {
        // GIVEN a workspace config
        val tempFile = Files.createTempFile("workspace_config_write", ".json")
        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        val config = WorkspaceConfigData(
          vaults = mapOf(
            "notes" to VaultConfig(),
            "projects/work" to VaultConfig()
          )
        )

        // WHEN writing the config
        runBlocking { configJson.write(config) }

        // THEN the file should contain correct JSON
        val writtenContent = Files.readString(tempFile)
        writtenContent shouldContain "\"_doc_format__thorg_doc_do_not_edit\""
        writtenContent shouldContain "\"_top_level__thorg_doc_do_not_edit\""
        writtenContent shouldContain "\"vaults\""
        writtenContent shouldContain "\"vaults__thorg_doc_do_not_edit\""
        writtenContent shouldContain "\"notes\""
        writtenContent shouldContain "\"projects/work\""

        Files.deleteIfExists(tempFile)
      }

      it("should preserve unknown fields from previous read") {
        // GIVEN a file with unknown fields (user's unknown fields keep their original naming)
        val tempFile = Files.createTempFile("workspace_config_preserve", ".json")
        val jsonWithUnknown = """
          {
            "_doc_format__thorg_doc_do_not_edit": "Keys ending in __thorg_doc_do_not_edit describe their sibling key",
            "_top_level__thorg_doc_do_not_edit": "Configuration of Thorg Workspace",
            "vaults": {
              "notes": {}
            },
            "vaults__thorg_doc_do_not_edit": "Defines vaults",
            "unknownField": "should be preserved",
            "unknownField_doc": "Unknown field documentation"
          }
        """.trimIndent()
        Files.writeString(tempFile, jsonWithUnknown)

        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        // WHEN reading and then writing
        val config = runBlocking { configJson.read() }
        val modifiedConfig = config.copy(
          vaults = mapOf(
            "notes" to VaultConfig(),
            "projects/new" to VaultConfig()
          )
        )
        runBlocking { configJson.write(modifiedConfig) }

        // THEN unknown fields should be preserved
        val writtenContent = Files.readString(tempFile)
        writtenContent shouldContain "unknownField"
        writtenContent shouldContain "should be preserved"
        writtenContent shouldContain "projects/new"

        Files.deleteIfExists(tempFile)
      }

      it("should write valid JSON without prior read") {
        // GIVEN a new workspace config (no prior read)
        val tempFile = Files.createTempFile("workspace_config_write_new", ".json")
        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        val config = WorkspaceConfigData(
          vaults = mapOf("notes" to VaultConfig())
        )

        // WHEN writing the config
        runBlocking { configJson.write(config) }

        // THEN the file should be valid and readable
        val readBackConfig = runBlocking { configJson.read() }
        readBackConfig.vaults.size shouldBe 1
        readBackConfig.vaults.containsKey("notes") shouldBe true

        Files.deleteIfExists(tempFile)
      }
    }

    describe("round-trip") {

      it("should maintain data integrity through read-write cycle") {
        // GIVEN a workspace config
        val tempFile = Files.createTempFile("workspace_config_roundtrip", ".json")
        val configJson = WorkspaceConfigJson(filePath(tempFile.toString()))

        val originalConfig = WorkspaceConfigData(
          vaults = mapOf(
            "notes" to VaultConfig(),
            "projects/work" to VaultConfig(),
            "archive/2024" to VaultConfig()
          )
        )

        // WHEN writing and reading back
        runBlocking { configJson.write(originalConfig) }
        val readConfig = runBlocking { configJson.read() }

        // THEN the data should be identical
        readConfig.vaults.size shouldBe originalConfig.vaults.size
        readConfig.vaults.keys shouldBe originalConfig.vaults.keys

        Files.deleteIfExists(tempFile)
      }
    }
  }
})
