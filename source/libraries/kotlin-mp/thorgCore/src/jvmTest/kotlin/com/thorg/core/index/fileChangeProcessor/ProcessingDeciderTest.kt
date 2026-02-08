package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.IsVaultChecker
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.index.fileChangeProcessor.data.StagedEntry
import com.thorg.core.index.fileChangeProcessor.data.StagedEntrySource
import com.thorg.core.index.fileChangeProcessor.data.StagedResult
import com.thorg.core.orchestration.events.data.IndexChangeRequestEvent
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.io.File

/**
 * Unit tests for [ProcessingDecider].
 *
 * Tests the public [ProcessingDecider.splitByWhetherWeWillProcessOrNot] API.
 * The private `shouldProcess` method is exercised indirectly through the split result membership.
 */
class ProcessingDeciderTest :
  AsgardDescribeSpec({

    // --- Test Helpers ---

    /** Creates an [IsVaultChecker] stub that returns [isValid] for all directories. */
    fun stubVaultChecker(isValid: Boolean) = object : IsVaultChecker {
      override suspend fun isValidVault(directoryPath: FilePath?): Boolean = isValid
    }

    /** Creates a [StagedEntry] for a TO_INDEX intent pointing at [path]. */
    fun toIndexEntry(path: FilePath): StagedEntry =
      StagedEntry(
        source = StagedEntrySource.FromExplicitRequest(
          IndexChangeRequestEvent(
            filePath = path,
            intent = IndexIntent.TO_INDEX,
          ),
        ),
      )

    /** Creates a [StagedEntry] for a TO_DEINDEX intent pointing at [path]. */
    fun toDeindexEntry(path: FilePath): StagedEntry =
      StagedEntry(
        source = StagedEntrySource.FromExplicitRequest(
          IndexChangeRequestEvent(
            filePath = path,
            intent = IndexIntent.TO_DEINDEX,
          ),
        ),
      )

    /** Creates a [StagedResult] with the given entries split by their intent. */
    fun stagedResult(
      toIndex: List<StagedEntry> = emptyList(),
      toDeindex: List<StagedEntry> = emptyList(),
    ): StagedResult = StagedResult(toDeindex = toDeindex, toIndex = toIndex)

    // --- Temporary filesystem setup for ifExistsMustBeAFile checks ---
    val tempDir = File("./.tmp/processingDeciderTest_${System.nanoTime()}")
    tempDir.mkdirs()

    val tempFile = File(tempDir, "test-note.md")
    tempFile.createNewFile()

    val tempSubDir = File(tempDir, ".thorg")
    tempSubDir.mkdirs()

    afterSpec {
      tempSubDir.deleteRecursively()
      tempFile.delete()
      tempDir.deleteRecursively()
    }

    // --- Tests ---

    describe("GIVEN a StagedResult with file in valid vault") {
      val vaultChecker = stubVaultChecker(isValid = true)
      val decider = ProcessingDecider(vaultChecker)
      val entry = toIndexEntry(filePath(tempFile.absolutePath))
      val input = stagedResult(toIndex = listOf(entry))

      describe("WHEN splitByWhetherWeWillProcessOrNot") {
        val result = decider.splitByWhetherWeWillProcessOrNot(input)

        it("THEN the file appears in toProcess.toIndex") {
          result.toProcess.toIndex shouldContainExactly listOf(entry)
        }

        it("THEN toIgnoreDueToBeingOutOfVault.toIndex is empty") {
          result.toIgnoreDueToBeingOutOfVault.toIndex shouldBe emptyList()
        }
      }
    }

    describe("GIVEN a StagedResult with file NOT in vault") {
      val vaultChecker = stubVaultChecker(isValid = false)
      val decider = ProcessingDecider(vaultChecker)
      val entry = toIndexEntry(filePath(tempFile.absolutePath))
      val input = stagedResult(toIndex = listOf(entry))

      describe("WHEN splitByWhetherWeWillProcessOrNot") {
        val result = decider.splitByWhetherWeWillProcessOrNot(input)

        it("THEN the file appears in toIgnoreDueToBeingOutOfVault.toIndex") {
          result.toIgnoreDueToBeingOutOfVault.toIndex shouldContainExactly listOf(entry)
        }

        it("THEN toProcess.toIndex is empty") {
          result.toProcess.toIndex shouldBe emptyList()
        }
      }
    }

    describe("GIVEN directory path in vault (.thorg directory case)") {
      val vaultChecker = stubVaultChecker(isValid = true)
      val decider = ProcessingDecider(vaultChecker)
      val entry = toIndexEntry(filePath(tempSubDir.absolutePath))
      val input = stagedResult(toIndex = listOf(entry))

      describe("WHEN splitByWhetherWeWillProcessOrNot") {
        val result = decider.splitByWhetherWeWillProcessOrNot(input)

        it("THEN directory appears in toIgnoreDueToBeingOutOfVault.toIndex") {
          result.toIgnoreDueToBeingOutOfVault.toIndex shouldContainExactly listOf(entry)
        }

        it("THEN toProcess.toIndex is empty") {
          result.toProcess.toIndex shouldBe emptyList()
        }
      }
    }

    describe("GIVEN deleted file path in vault (file does not exist on disk)") {
      val vaultChecker = stubVaultChecker(isValid = true)
      val decider = ProcessingDecider(vaultChecker)
      val nonExistentPath = filePath(tempDir.absolutePath, "deleted-note.md")
      val entry = toIndexEntry(nonExistentPath)
      val input = stagedResult(toIndex = listOf(entry))

      describe("WHEN splitByWhetherWeWillProcessOrNot") {
        val result = decider.splitByWhetherWeWillProcessOrNot(input)

        it("THEN deleted file appears in toProcess.toIndex") {
          result.toProcess.toIndex shouldContainExactly listOf(entry)
        }

        it("THEN toIgnoreDueToBeingOutOfVault.toIndex is empty") {
          result.toIgnoreDueToBeingOutOfVault.toIndex shouldBe emptyList()
        }
      }
    }

    describe("GIVEN deindex events") {
      val vaultChecker = stubVaultChecker(isValid = false)
      val decider = ProcessingDecider(vaultChecker)
      val deindexEntry = toDeindexEntry(filePath(tempFile.absolutePath))
      val input = stagedResult(toDeindex = listOf(deindexEntry))

      describe("WHEN splitByWhetherWeWillProcessOrNot") {
        val result = decider.splitByWhetherWeWillProcessOrNot(input)

        it("THEN deindex events always go to toProcess.toDeIndex") {
          result.toProcess.toDeindex shouldContainExactly listOf(deindexEntry)
        }

        it("THEN toIgnoreDueToBeingOutOfVault.toDeindex is empty") {
          result.toIgnoreDueToBeingOutOfVault.toDeindex shouldBe emptyList()
        }
      }
    }
  })
