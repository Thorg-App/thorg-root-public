package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

import com.asgard.core.file.Directory
import com.asgard.core.file.FileExtension
import com.asgard.core.testTools.tmpFile
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.testutil.TF
import com.thorg.testsetup.CommonTF
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

/**
 * Tests for [DendronVaultConfigReaderImpl].
 *
 * Two testing strategies:
 * 1. Unit tests with inline YAML strings (fast, self-documenting)
 * 2. Integration tests with GitDrivenTester (real-world validation)
 */
@OptIn(ExperimentalKotest::class)
class DendronVaultConfigReaderImplTest : AsgardDescribeSpec({

  describe("DendronVaultConfigReaderImpl") {

    describe("GIVEN inline YAML") {

      it("THEN parses single vault correctly") {
        // GIVEN
        val yamlContent = """
          workspace:
            vaults:
              - fsPath: notes
        """.trimIndent()
        val reader = readerFromYamlString(yamlContent)

        // WHEN
        val vaults = reader.readVaultEntries()

        // THEN
        vaults.size shouldBe 1
        vaults[0].fsPath shouldBe "notes"
      }

      it("THEN parses multiple vaults preserving order") {
        // GIVEN
        val yamlContent = """
          workspace:
            vaults:
              - fsPath: vault1
              - fsPath: vault2
        """.trimIndent()
        val reader = readerFromYamlString(yamlContent)

        // WHEN
        val vaults = reader.readVaultEntries()

        // THEN
        vaults.size shouldBe 2
        vaults[0].fsPath shouldBe "vault1"
        vaults[1].fsPath shouldBe "vault2"
      }

      it("THEN appends /notes for self-contained vault") {
        // GIVEN
        val yamlContent = """
          workspace:
            vaults:
              - fsPath: myVault
                selfContained: true
        """.trimIndent()
        val reader = readerFromYamlString(yamlContent)

        // WHEN
        val vaults = reader.readVaultEntries()

        // THEN
        vaults[0].fsPath shouldBe "myVault/notes"
      }

      it("THEN handles selfContained=false as regular vault") {
        // GIVEN
        val yamlContent = """
          workspace:
            vaults:
              - fsPath: myVault
                selfContained: false
        """.trimIndent()
        val reader = readerFromYamlString(yamlContent)

        // WHEN
        val vaults = reader.readVaultEntries()

        // THEN
        vaults[0].fsPath shouldBe "myVault"
      }

      it("THEN handles mixed vaults correctly") {
        // GIVEN
        val yamlContent = """
          workspace:
            vaults:
              - fsPath: regular
              - fsPath: contained
                selfContained: true
        """.trimIndent()
        val reader = readerFromYamlString(yamlContent)

        // WHEN
        val vaults = reader.readVaultEntries()

        // THEN
        vaults[0].fsPath shouldBe "regular"
        vaults[1].fsPath shouldBe "contained/notes"
      }

      it("THEN throws for missing vaults section") {
        // GIVEN
        val yamlContent = """
          workspace:
            someOther: value
        """.trimIndent()
        val reader = readerFromYamlString(yamlContent)

        // WHEN/THEN
        shouldThrow<DendronYamlParseException> {
          reader.readVaultEntries()
        }
      }

      it("THEN throws for invalid vault entry (missing fsPath)") {
        // GIVEN
        val yamlContent = """
          workspace:
            vaults:
              - notFsPath: value
        """.trimIndent()
        val reader = readerFromYamlString(yamlContent)

        // WHEN/THEN
        shouldThrow<DendronYamlParseException> {
          reader.readVaultEntries()
        }
      }

      it("THEN parses vault with nested path") {
        // GIVEN
        val yamlContent = """
          workspace:
            vaults:
              - fsPath: dependencies/localhost/myVault
        """.trimIndent()
        val reader = readerFromYamlString(yamlContent)

        // WHEN
        val vaults = reader.readVaultEntries()

        // THEN
        vaults[0].fsPath shouldBe "dependencies/localhost/myVault"
      }

      it("THEN parses empty vault list") {
        // GIVEN
        val yamlContent = """
          workspace:
            vaults: []
        """.trimIndent()
        val reader = readerFromYamlString(yamlContent)

        // WHEN
        val vaults = reader.readVaultEntries()

        // THEN
        vaults.size shouldBe 0
      }
    }

    describe("GIVEN GitDrivenTester repo").config(enabledIf = { isIntegTestEnabled() }) {

      it("SHOULD parse single regular vault (commit 1532e79)") {
        // GIVEN
        val (_, reader) = setupReaderForCommit("1532e79")

        // WHEN
        val vaults = reader.readVaultEntries()

        // THEN - Note: dendron.yml in test data uses "./" prefix for relative paths
        vaults.size shouldBe 1
        vaults[0].fsPath shouldBe "./vault1"
      }

      it("SHOULD parse two regular vaults (commit f5987b7)") {
        // GIVEN
        val (_, reader) = setupReaderForCommit("f5987b7")

        // WHEN
        val vaults = reader.readVaultEntries()

        // THEN - Note: dendron.yml in test data uses "./" prefix for relative paths
        vaults.size shouldBe 2
        vaults[0].fsPath shouldBe "./vault1"
        vaults[1].fsPath shouldBe "./vault2"
      }

      it("SHOULD handle mixed vaults: regular + self-contained (commit 33d4a09)") {
        // GIVEN
        val (_, reader) = setupReaderForCommit("33d4a09")

        // WHEN
        val vaults = reader.readVaultEntries()

        // THEN - Note: dendron.yml in test data uses "./" prefix for relative paths
        vaults.size shouldBe 2
        vaults[0].fsPath shouldBe "./simpleVault1"
        vaults[1].fsPath shouldBe "dependencies/localhost/selfContainedVault1/notes"
      }
    }
  }
})

/**
 * Creates a [DendronVaultConfigReader] from inline YAML string.
 */
private suspend fun readerFromYamlString(yamlContent: String): DendronVaultConfigReader {
  val tempFile = tmpFile(FileExtension.YAML)
  tempFile.writeText(yamlContent)
  val yamlFile = CommonTF.yamlMapper.fromYamlFile(tempFile)
  return DendronVaultConfigReaderImpl(yamlFile)
}

/**
 * Creates a [DendronVaultConfigReader] from a specific commit in the test data repository.
 */
private suspend fun setupReaderForCommit(commitRevString: String): Pair<Directory, DendronVaultConfigReader> {
  val gitDrivenTester = TF.gitDrivenTester("DendronVaultConfigReaderImplTest")
  gitDrivenTester.setStateToCommit(commitRevString)

  val repoDir = gitDrivenTester.repoDirectory()
  val yamlFile = CommonTF.yamlMapper.fromYamlFile(repoDir.resolve("dendron.yml"))
  val reader = DendronVaultConfigReaderImpl(yamlFile)

  return Pair(repoDir, reader)
}
