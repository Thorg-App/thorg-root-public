package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance

import com.asgard.core.out.LogLevel
import com.asgard.core.util.time.Stopwatch
import com.asgard.testTools.extensionMethods.sample
import com.asgard.testTools.isEnduranceTestEnabled
import com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance.util.getHealthVerifier
import com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance.util.preCopyNotesToStagingDir
import com.thorg.sla.data.EnduranceWithSettlingSLAConfig
import com.thorg.sla.impl.ThorgSLA
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.data.Copied
import com.thorg.testsetup.data.PreCopied
import io.kotest.common.ExperimentalKotest
import kotlinx.coroutines.delay

@OptIn(ExperimentalKotest::class)
class NotesAddModifyDeleteWithSettlingAfterEachStepEnduranceTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(NotesAddModifyDeleteWithSettlingAfterEachStepEnduranceTest::class)
      val simpleClassName = NotesAddModifyDeleteWithSettlingAfterEachStepEnduranceTest::class.simpleName!!

      describe("test_class=[$simpleClassName]").config(isEnduranceTestEnabled()) {
        val enduranceConfig = ThorgSLA.ThorgEnduranceSLA.addModifyDeleteConfigWithSettlingAfterEachStep

        it("test_class=[$simpleClassName] for enduranceConfig=[$enduranceConfig]") {
          val healthVerifier = getHealthVerifier(enduranceConfig.healthVerifierThresholds)
          val preCopied = preCopyNotesToStagingDir(enduranceConfig.howManyNotes)

          val stopwatch = Stopwatch().start()
          while (stopwatch.elapsed() < enduranceConfig.howLongToEndure) {
            out.infoHighlight("Starting: Create new notes in vault.")
            copyOriginalNotesInPerformAssertions(preCopied, enduranceConfig)

            out.infoHighlight("Starting: Modify notes in vault.")
            val copied = copyReverseIdNotesInPerformAssertions(preCopied, enduranceConfig)

            out.infoHighlight("Starting: Delete notes in vault.")
            deleteNotesPerformAssertions(copied, enduranceConfig)

            out.infoHighlight("Starting: Health checks.")
            delay(enduranceConfig.howLongToWaitBeforeHealthChecks)
            healthVerifier.verify()

            // Let's verify the logs on each iteration as we well to have quicker
            // failure if required.
            out.infoHighlight("Starting: Log level checks.")
            verifyNoOutLinesAtOrAbove(LogLevel.DATA_ERROR)
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forEnduranceTest(),
  )

private suspend fun ThorgKernelDescribeSpec.deleteNotesPerformAssertions(
  copied: Copied,
  enduranceConfig: EnduranceWithSettlingSLAConfig,
) {
  copied.searchTestNotes.forEach { note ->
    note.file.delete()
  }

  kernel.awaitZeroOutstandingEventsWithMinDelay(enduranceConfig.maxAllowedTimeForSettling)

  copied.searchTestNotes.sample(enduranceConfig.sampleSize).forEach { note ->
    kernel.asserter.assertNotInIndex(note)
  }
}

private suspend fun ThorgKernelDescribeSpec.copyOriginalNotesInPerformAssertions(
  preCopied: PreCopied,
  enduranceConfig: EnduranceWithSettlingSLAConfig,
) {
  val originalMoved = preCopied.stagedAsIs.copyToDestinationDirectory()

  kernel.awaitZeroOutstandingEventsWithMinDelay(enduranceConfig.maxAllowedTimeForSettling)

  originalMoved.searchTestNotes
    .sample(enduranceConfig.sampleSize)
    .forEach { testNote ->
      kernel.asserter.assertSearchable(testNote)

      kernel.asserter.assertNotSearchableByReverseId(testNote)
    }
}

private suspend fun ThorgKernelDescribeSpec.copyReverseIdNotesInPerformAssertions(
  preCopied: PreCopied,
  enduranceConfig: EnduranceWithSettlingSLAConfig,
): Copied {
  val reversedIDNotes = preCopied.appendedReverseId.copyToDestinationDirectory()

  kernel.awaitZeroOutstandingEventsWithMinDelay(enduranceConfig.maxAllowedTimeForSettling)

  reversedIDNotes.searchTestNotes
    .sample(enduranceConfig.sampleSize)
    .forEach { testNote ->
      kernel.asserter.assertSearchable(testNote)

      kernel.asserter.assertSearchableByReversedID(testNote)
    }

  return reversedIDNotes
}
