package com.thorg.core.kernel.vault

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

/**
 * Integration tests for [kernel.api.vault.getVaultsForRegistration].
 *
 * Tests that only eligible unregistered directories with valid root.md are returned.
 */
@OptIn(ExperimentalKotest::class)
class GetVaultsForRegistration_IntegTest :
  ThorgKernelDescribeSpec(
    {
      describe(GetVaultsForRegistration_IntegTest::class.simpleName!!).config(enabledIf = { isIntegTestEnabled() }) {

        // This test MUST be first - runs before any test creates directories in the workspace
        describe("GIVEN workspace with only registered vaults (no unregistered eligible directories)") {

          it("WHEN getVaultsForRegistration THEN returns empty list") {
            // GIVEN - kernel has registered vaults, no unregistered directories with valid root.md exist yet
            val registeredVaults = kernel.workspace().getVaults()
            registeredVaults.size shouldBe 2

            // WHEN
            val eligibleDirs = kernel.api.vault.getVaultsForRegistration()

            // THEN
            eligibleDirs.shouldBeEmpty()
          }
        }

        describe("GIVEN workspace with one registered vault AND one unregistered eligible directory") {

          it("WHEN getVaultsForRegistration THEN returns only the unregistered directory") {
            // GIVEN - kernel already has registered vaults
            val registeredVaults = kernel.workspace().getVaults()
            registeredVaults.size shouldBe 2

            // Create an unregistered directory with valid root.md
            val unregisteredDir = kernel.workspace().directoryWorkspace.resolveDirectory("unregistered-eligible-vault")
            unregisteredDir.mkdirs()
            val rootMdFile = unregisteredDir.resolve("root.md")
            rootMdFile.writeText(
              """
              ---
              id: test-unique-id-for-registration-123
              title: root
              ---
              """.trimIndent(),
            )

            // WHEN
            val eligibleDirs = kernel.api.vault.getVaultsForRegistration()

            // THEN - should contain the unregistered directory
            val eligiblePaths = eligibleDirs.map { it.path.absoluteNormalizedPathStr }
            eligiblePaths shouldContain unregisteredDir.path.absoluteNormalizedPathStr
          }
        }

        describe("GIVEN workspace with directory having no root.md") {

          it("WHEN getVaultsForRegistration THEN that directory is NOT included") {
            // GIVEN
            val dirWithoutRootMd = kernel.workspace().directoryWorkspace.resolveDirectory("dir-without-root-md")
            dirWithoutRootMd.mkdirs()

            // WHEN
            val eligibleDirs = kernel.api.vault.getVaultsForRegistration()

            // THEN - directory without root.md should NOT be included
            eligibleDirs.none { it.path.absoluteNormalizedPathStr == dirWithoutRootMd.path.absoluteNormalizedPathStr } shouldBe true
          }
        }

        describe("GIVEN workspace with directory having malformed root.md (no id)") {

          it("WHEN getVaultsForRegistration THEN that directory is NOT included") {
            // GIVEN
            val dirWithMalformedRootMd = kernel.workspace().directoryWorkspace.resolveDirectory("dir-malformed-root-md")
            dirWithMalformedRootMd.mkdirs()
            val rootMdFile = dirWithMalformedRootMd.resolve("root.md")
            rootMdFile.writeText(
              """
              ---
              title: root without id
              created: 1234567890
              ---
              """.trimIndent(),
            )

            // WHEN
            val eligibleDirs = kernel.api.vault.getVaultsForRegistration()

            // THEN - directory with malformed root.md should NOT be included
            eligibleDirs.none { it.path.absoluteNormalizedPathStr == dirWithMalformedRootMd.path.absoluteNormalizedPathStr } shouldBe true
          }
        }

        describe("GIVEN workspace with hidden directory having valid root.md") {

          it("WHEN getVaultsForRegistration THEN that hidden directory is NOT included") {
            // GIVEN - create hidden directory (starts with .)
            val hiddenDir = kernel.workspace().directoryWorkspace.resolveDirectory(".hidden-vault-dir")
            hiddenDir.mkdirs()
            val rootMdFile = hiddenDir.resolve("root.md")
            rootMdFile.writeText(
              """
              ---
              id: hidden-vault-id-456
              title: root
              ---
              """.trimIndent(),
            )

            // WHEN
            val eligibleDirs = kernel.api.vault.getVaultsForRegistration()

            // THEN - hidden directory should NOT be included
            eligibleDirs.none { it.path.absoluteNormalizedPathStr == hiddenDir.path.absoluteNormalizedPathStr } shouldBe true
          }
        }

        describe("GIVEN workspace with multiple eligible directories") {

          it("WHEN getVaultsForRegistration THEN returns all eligible directories") {
            // GIVEN
            val eligibleDir1 = kernel.workspace().directoryWorkspace.resolveDirectory("eligible-vault-1")
            eligibleDir1.mkdirs()
            eligibleDir1.resolve("root.md").writeText(
              """
              ---
              id: eligible-vault-id-1
              title: root
              ---
              """.trimIndent(),
            )

            val eligibleDir2 = kernel.workspace().directoryWorkspace.resolveDirectory("eligible-vault-2")
            eligibleDir2.mkdirs()
            eligibleDir2.resolve("root.md").writeText(
              """
              ---
              id: eligible-vault-id-2
              title: root
              ---
              """.trimIndent(),
            )

            // Also create an ineligible directory (no root.md) to verify it's filtered out
            val ineligibleDir = kernel.workspace().directoryWorkspace.resolveDirectory("ineligible-vault-for-multi-test")
            ineligibleDir.mkdirs()

            // WHEN
            val eligibleDirs = kernel.api.vault.getVaultsForRegistration()
            val eligiblePaths = eligibleDirs.map { it.path.absoluteNormalizedPathStr }

            // THEN - both eligible directories should be included
            eligiblePaths shouldContain eligibleDir1.path.absoluteNormalizedPathStr
            eligiblePaths shouldContain eligibleDir2.path.absoluteNormalizedPathStr

            // AND ineligible directory should NOT be included
            eligiblePaths.contains(ineligibleDir.path.absoluteNormalizedPathStr) shouldBe false
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
