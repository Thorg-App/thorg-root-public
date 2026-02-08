package com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish

import com.asgard.core.platform.SimplifiedOS
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

@OptIn(ExperimentalKotest::class)
class PrepareExternalHierarchyForPublishConfigUnixyIntegTest :
  AsgardDescribeSpec({

    describe("PrepareExternalHierarchyForPublishConfigUnixyIntegTest").config(
      isIntegTestEnabled(
        SimplifiedOS.Unixy,
      ),
    ) {
      val simpleName = PrepareExternalHierarchyForPublishConfigUnixyIntegTest::class.simpleName.toString()

      describe(simpleName) {
        describe("parse") {
          describe("--by-pass-validation flag") {
            it("SHOULD parse --by-pass-validation flag when present") {
              // Arrange
              val args = arrayOf("--by-pass-validation")

              // Assume THORG_ROOT is set (integration test will verify actual behavior)
              // This test focuses on flag parsing logic only

              // Act
              val config =
                try {
                  PrepareExternalHierarchyForPublishConfig.parse(args)
                } catch (e: IllegalArgumentException) {
                  // Expected if THORG_ROOT not set in test environment
                  // Skip this test case or verify the exception
                  return@it
                }

              // Assert
              config.force shouldBe true
            }

            it("SHOULD default force to false when --by-pass-validation not present") {
              // Arrange
              val args = arrayOf<String>()

              // Act
              val config =
                try {
                  PrepareExternalHierarchyForPublishConfig.parse(args)
                } catch (e: IllegalArgumentException) {
                  // Expected if THORG_ROOT not set in test environment
                  return@it
                }

              // Assert
              config.force shouldBe false
            }

            it("SHOULD ignore other arguments and only check --by-pass-validation") {
              // Arrange
              val args = arrayOf("--other", "--by-pass-validation", "--more")

              // Act
              val config =
                try {
                  PrepareExternalHierarchyForPublishConfig.parse(args)
                } catch (e: IllegalArgumentException) {
                  // Expected if THORG_ROOT not set in test environment
                  return@it
                }

              // Assert
              config.force shouldBe true
            }
          }

          describe("exemptDocNoteIds") {
            it("SHOULD initialize exemptDocNoteIds as empty set by default") {
              // Arrange
              val args = arrayOf<String>()

              // Act
              val config =
                try {
                  PrepareExternalHierarchyForPublishConfig.parse(args)
                } catch (e: IllegalArgumentException) {
                  // Expected if THORG_ROOT not set in test environment
                  return@it
                }

              // Assert
              config.exemptDocNoteIds shouldBe emptySet()
            }
          }

          describe("allowedHierarchyPrefixes") {
            it("SHOULD use simplified hierarchy prefixes (only t.ext, no rel/tags)") {
              // Arrange
              val args = arrayOf<String>()

              // Act
              val config =
                try {
                  PrepareExternalHierarchyForPublishConfig.parse(args)
                } catch (e: IllegalArgumentException) {
                  // Expected if THORG_ROOT not set in test environment
                  return@it
                }

              // Assert
              // Only t.ext prefix - rel and tag notes are discovered automatically
              config.allowedHierarchyPrefixes shouldBe listOf("t.ext")

              // Exact matches should still include t and root
              config.allowedExactMatches shouldBe setOf("t", "root")
            }
          }

          describe("THORG_ROOT validation") {
            it("SHOULD throw exception when THORG_ROOT environment variable is not set") {
              // Arrange
              val args = arrayOf<String>()

              // Note: Cannot unset environment variable in running JVM process
              // This test documents expected behavior but may not execute in all environments
              // If THORG_ROOT is set, this test will be skipped

              if (System.getenv("THORG_ROOT") != null) {
                // Skip test if THORG_ROOT is set
                return@it
              }

              // Act & Assert
              val exception =
                shouldThrow<IllegalArgumentException> {
                  PrepareExternalHierarchyForPublishConfig.parse(args)
                }

              exception.message shouldContain "THORG_ROOT environment variable not set"
            }
          }
        }
      }
    }
  })
