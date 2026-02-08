package com.thorg.core.index

import com.asgard.core.file.impl.filePath
import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.exception.NoteCouldNotBeIndexedException
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.testExtensions.pathForNote
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

/**
 * Integration tests for EnsureNoteIndexedLogic via ThorgKernel.getOrIndexNote.
 */
@OptIn(ExperimentalKotest::class)
class EnsureNoteIndexedLogicIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("getOrIndexNote").config(enabledIf = { isIntegTestEnabled() }) {
        val vault = kernel.workspace().getVaults().first()

        it("SHOULD index valid note with frontmatter") {
          val noteName = "test.valid.note"
          val noteContent =
            """
            ---
            id: validid123
            updated: 1688620116019
            ---
            # Test Note
            """.trimIndent()

          val notePath = vault.pathForNote(noteName)
          com.asgard.core.file
            .file(notePath)
            .writeText(noteContent)

          val note = kernel.getOrIndexNote(notePath.absoluteNormalizedPathStr)

          note.id shouldBe "validid123"
          note.noteNameOriginalCase shouldBe noteName
        }

        it("SHOULD return immediately if note already indexed") {
          val existingNote = kernel.createNewNote("already.indexed", vault = vault)
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          kernel.testOutManager.clearAccumulatedLines()

          val result = kernel.getOrIndexNote(existingNote.fullFilePathStr)

          result.id shouldBe existingNote.id

          // Verify fast path log message
          // TODO: Fix log verification method name
          // kernel.testOutManager.verifyHasMessage("ensure_indexed_fast_path")
        }

        it("SHOULD throw NoteCouldNotBeIndexedException for note without frontmatter") {
          val noteName = "invalid.no.frontmatter"
          val notePath = vault.pathForNote(noteName)
          com.asgard.core.file
            .file(notePath)
            .writeText("# Just a heading, no frontmatter")

          val exception =
            shouldThrow<NoteCouldNotBeIndexedException> {
              kernel.getOrIndexNote(notePath.absoluteNormalizedPathStr)
            }

          exception.values.any { it.value == notePath.absoluteNormalizedPathStr } shouldBe true

          // Verify specific parse error was logged
          // TODO: Fix log verification method name
          // kernel.testOutManager.verifyHasMessage("File does not have valid frontmatter")
        }

        it("SHOULD throw NoteCouldNotBeIndexedException for note with id containing spaces") {
          val noteName = "invalid.id.spaces"
          val noteContent =
            """
            ---
            id: has spaces
            updated: 1688620116019
            ---
            # Test Note
            """.trimIndent()

          val notePath = vault.pathForNote(noteName)
          com.asgard.core.file
            .file(notePath)
            .writeText(noteContent)

          val exception =
            shouldThrow<NoteCouldNotBeIndexedException> {
              kernel.getOrIndexNote(notePath.absoluteNormalizedPathStr)
            }

          exception.values.any { it.value == notePath.absoluteNormalizedPathStr } shouldBe true
        }

        it("SHOULD throw NoteCouldNotBeIndexedException for note with missing id") {
          val noteName = "invalid.missing.id"
          val noteContent =
            """
            ---
            updated: 1688620116019
            ---
            # Test Note
            """.trimIndent()

          val notePath = vault.pathForNote(noteName)
          com.asgard.core.file
            .file(notePath)
            .writeText(noteContent)

          val exception =
            shouldThrow<NoteCouldNotBeIndexedException> {
              kernel.getOrIndexNote(notePath.absoluteNormalizedPathStr)
            }

          exception.values.any { it.value == notePath.absoluteNormalizedPathStr } shouldBe true
        }

        it("SHOULD parse note without updated date successfully (updated field is no longer required)") {
          val noteName = "valid.no.updated"
          val noteContent =
            """
            ---
            id: validid123
            ---
            # Test Note
            """.trimIndent()

          val notePath = vault.pathForNote(noteName)
          com.asgard.core.file
            .file(notePath)
            .writeText(noteContent)

          val result = kernel.getOrIndexNote(notePath.absoluteNormalizedPathStr)

          result.id shouldBe "validid123"
        }

        it("SHOULD throw IllegalArgumentException for non-existent file") {
          val vaultDirPath = filePath(vault.directory.absoluteNormalizedPathStr)
          val nonExistentPath =
            vaultDirPath.resolveStrictlyPrefixed(filePath("does", "not", "exist.md")).absoluteNormalizedPathStr

          shouldThrow<IllegalArgumentException> {
            kernel.getOrIndexNote(nonExistentPath)
          }
        }

        it("SHOULD throw NoteCouldNotBeIndexedException for non-markdown file") {
          val fileName = "test.txt"
          val file = vault.directory.resolve(fileName)
          file.writeText("Plain text content")

          val exception =
            shouldThrow<NoteCouldNotBeIndexedException> {
              kernel.getOrIndexNote(file.path.absoluteNormalizedPathStr)
            }

          exception.values.any { it.value == file.path.absoluteNormalizedPathStr } shouldBe true
        }

        it("SHOULD throw IllegalArgumentException for file outside vault") {
          // Create temp file outside any vault (using system temp directory for cross-platform compatibility)
          val tempFilePath =
            com.asgard.core.file.impl
              .filePath(System.getProperty("java.io.tmpdir"), "test-outside-vault-${System.currentTimeMillis()}.md")
          val tempFile =
            com.asgard.core.file
              .file(tempFilePath)
          tempFile.writeText(
            """
            ---
            id: outsideid
            updated: 1688620116019
            ---
            # Outside Vault
            """.trimIndent(),
          )

          try {
            val exception =
              shouldThrow<IllegalArgumentException> {
                kernel.getOrIndexNote(tempFilePath.absoluteNormalizedPathStr)
              }

            exception.message!! shouldContain "not in a vault"
          } finally {
            tempFile.delete()
          }
        }
      }
    },
    config =
      testConfig(),
  )

private fun testConfig(): ThorgKernelDescribeSpecConfig {
  val thorgTestContext = ThorgTestContext(
    fileWatcherFactory = FakeFileWatcherFactory(),
  )

  return ThorgKernelDescribeSpecConfig(
    thorgTestContext = thorgTestContext,
    kernelFactoryMethod = {
      ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
        listOf(WorkspaceStateMarker.SearchIsReady),
        "ensure-note-indexed-test",
        thorgTestContext = thorgTestContext,
      )
    },
    asgardDescribeSpecConfig =
      AsgardDescribeSpecConfig(
        testOutManager = thorgTestContext.testOutManager,
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.WARN_AND_ABOVE,
      ),
  )
}
