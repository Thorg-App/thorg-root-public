package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.file.file
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.index.fileChangeProcessor.awaiter.SingleFileProcessedAwaiter
import com.thorg.core.markdown.shallowParse.impl.FILE_WAS_YANKED_LOG_MESSAGE
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import com.thorg.core.orchestration.events.data.ProcessingType
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.testExtensions.pathForNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

/**
 * Integ test for making sure [FileChangeEventProcessorL1] emits processed
 * notification for different scenarios.
 */
@OptIn(ExperimentalKotest::class)
class FileChangeEventProcessorL1NotificationProcessedIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("FileChangeEventProcessorL1 event emission").config(isIntegTestEnabled()) {
        val vault = kernel.workspace().getVaults().first()

        it("Successfully parsing note SHOULD emit processed event") {
          kernel.testOutManager.clearAccumulatedLines()

          val noteName = "test_success"
          val pathForNote = vault.pathForNote(noteName)

          // Register awaiter BEFORE creating note
          val awaiter = SingleFileProcessedAwaiter(pathForNote)
          kernel.registerEventListener(awaiter)

          // Create note (triggers automatic event)
          kernel.createNewNote(noteName, vault = vault)

          // Wait for event
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Verify ProcessingType
          val event = awaiter.getProcessedEvent()
          event.processingType shouldBe ProcessingType.PROCESSED

          // Verify note indexed
          kernel.asserter.assertOneAndOnlyOneNoteName(noteName)

          // Verify no errors
          kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
        }

        it("File missing during parse SHOULD emit processed event") {
          kernel.testOutManager.clearAccumulatedLines()

          val noteName = "test_missing"
          val pathForNote = vault.pathForNote(noteName)
          // Note: File deliberately NOT created - will trigger AsgardFileDoesNotExistException

          val awaiter = SingleFileProcessedAwaiter(pathForNote)
          kernel.registerEventListener(awaiter)

          // Emit event for non-existent file
          kernel.emitEvent(
            FileNotificationEvent(
              pathForNote,
              FileWatcherEventType.FileCreated,
              extraDebugInfo = "test_missing_file",
            ),
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Verify ProcessingType - deleted/missing files still get PROCESSED
          val event = awaiter.getProcessedEvent()
          event.processingType shouldBe ProcessingType.PROCESSED

          // Verify note NOT indexed
          kernel.asserter.assertNoNoteName(noteName)

          // Verify exception path was hit
          val logLines = kernel.testOutManager.accumulatedLines()
          logLines.any { it.message.contains(FILE_WAS_YANKED_LOG_MESSAGE) } shouldBe true
        }

        it("Note missing frontmatter SHOULD emit processed event") {
          kernel.testOutManager.clearAccumulatedLines()

          val noteName = "test_no_frontmatter"
          val pathForNote = vault.pathForNote(noteName)

          // Write invalid file
          file(pathForNote).writeText(MISSING_FRONTMATTER_CONTENT)

          val awaiter = SingleFileProcessedAwaiter(pathForNote)
          kernel.registerEventListener(awaiter)

          kernel.emitEvent(
            FileNotificationEvent(
              pathForNote,
              FileWatcherEventType.FileCreated,
              extraDebugInfo = "test_missing_frontmatter",
            ),
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Verify ProcessingType - missing frontmatter means couldn't parse
          val event = awaiter.getProcessedEvent()
          event.processingType shouldBe ProcessingType.NO_OP_COULD_NOT_SHALLOW_PARSE

          kernel.asserter.assertNoNoteName(noteName)

          val logLines = kernel.testOutManager.accumulatedLines()
          logLines.any { it.message.contains("file_without_frontmatter") } shouldBe true
        }

        it("Invalid frontmatter value SHOULD emit processed event") {
          kernel.testOutManager.clearAccumulatedLines()

          val noteName = "test_invalid_id"
          val pathForNote = vault.pathForNote(noteName)

          file(pathForNote).writeText(INVALID_ID_CONTENT)

          val awaiter = SingleFileProcessedAwaiter(pathForNote)
          kernel.registerEventListener(awaiter)

          kernel.emitEvent(
            FileNotificationEvent(
              pathForNote,
              FileWatcherEventType.FileCreated,
              extraDebugInfo = "test_invalid_id",
            ),
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Verify ProcessingType - invalid frontmatter means couldn't parse
          val event = awaiter.getProcessedEvent()
          event.processingType shouldBe ProcessingType.NO_OP_COULD_NOT_SHALLOW_PARSE

          kernel.asserter.assertNoNoteName(noteName)

          val logLines = kernel.testOutManager.accumulatedLines()
          logLines.any { it.message.contains("invalid_frontmatter_field") } shouldBe true
        }

        it("Missing required frontmatter field SHOULD emit processed event") {
          kernel.testOutManager.clearAccumulatedLines()

          val noteName = "test_missing_field"
          val pathForNote = vault.pathForNote(noteName)

          file(pathForNote).writeText(MISSING_REQUIRED_FIELD_CONTENT)

          val awaiter = SingleFileProcessedAwaiter(pathForNote)
          kernel.registerEventListener(awaiter)

          kernel.emitEvent(
            FileNotificationEvent(
              pathForNote,
              FileWatcherEventType.FileCreated,
              extraDebugInfo = "test_missing_required_field",
            ),
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Verify ProcessingType - missing required field means couldn't parse
          val event = awaiter.getProcessedEvent()
          event.processingType shouldBe ProcessingType.NO_OP_COULD_NOT_SHALLOW_PARSE

          kernel.asserter.assertNoNoteName(noteName)

          val logLines = kernel.testOutManager.accumulatedLines()
          logLines.any { it.message.contains("missing_required_frontmatter_field") } shouldBe true
        }

        it("Non-markdown file SHOULD emit NO_OP_DEEMED_NOT_MARKDOWN") {
          kernel.testOutManager.clearAccumulatedLines()

          val fileName = "test_non_markdown.txt"
          val pathForFile = vault.directory.path.resolveStrictlyPrefixed(fileName)

          // Create non-markdown file
          file(pathForFile).writeText("This is a plain text file, not markdown.")

          val awaiter = SingleFileProcessedAwaiter(pathForFile)
          kernel.registerEventListener(awaiter)

          kernel.emitEvent(
            FileNotificationEvent(
              pathForFile,
              FileWatcherEventType.FileCreated,
              extraDebugInfo = "test_non_markdown_file",
            ),
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Verify ProcessingType - non-markdown files should be skipped
          val event = awaiter.getProcessedEvent()
          event.processingType shouldBe ProcessingType.NO_OP_DEEMED_NOT_MARKDOWN

          // Verify file NOT indexed
          kernel.asserter.assertNoNoteName("test_non_markdown")

          // Verify no errors (this is expected behavior)
          kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
        }
      }
    },
    config = testConfig(),
  ) {
  companion object {
    private const val MISSING_FRONTMATTER_CONTENT = "# Just a heading, no frontmatter"

    private const val INVALID_ID_CONTENT = """---
id: has spaces
created: 1688620116019
updated: 1688620116019
---
# Test Note Invalid ID"""

    private const val MISSING_REQUIRED_FIELD_CONTENT = """---
created: 1688620116019
updated: 1688620116019
---
# Test Note Missing ID"""
  }
}

private fun testConfig(): ThorgKernelDescribeSpecConfig {
  val thorgTestContext = ThorgTestContext.empty()
  return ThorgKernelDescribeSpecConfig.forIntegTest(
    thorgTestContext = thorgTestContext,
    asgardDescribeSpecConfig =
      AsgardDescribeSpecConfig(
        testOutManager = thorgTestContext.testOutManager,
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.WARN_AND_ABOVE,
        autoClearOutLinesAfterTest = true,
      ),
  )
}
