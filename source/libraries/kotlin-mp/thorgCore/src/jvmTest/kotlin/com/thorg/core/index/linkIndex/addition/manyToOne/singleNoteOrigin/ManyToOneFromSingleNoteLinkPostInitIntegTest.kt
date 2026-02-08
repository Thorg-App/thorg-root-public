package com.thorg.core.index.linkIndex.addition.manyToOne.singleNoteOrigin

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.describeSpec.thorgKernelForTestsFactory
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.test.integsetup.waitToReachState
import io.kotest.common.ExperimentalKotest
import io.kotest.common.runBlocking

private val howManyLinksInOriginNote = 500

private val testDataProvider =
  runBlocking {
    ManyToOneFromSingleNoteTestProvider.standard(howManyLinks = howManyLinksInOriginNote)
  }

/**
 * Integration test for a many-to-one link scenario where multiple link syntaxes
 * within a single origin note all point to the same target note.
 * This test verifies that links are correctly established and identified when the
 * notes and links are created *after* the Thorg kernel has initialized and
 * directory monitoring has begun.
 */
@OptIn(ExperimentalKotest::class)
class ManyToOneFromSingleNoteLinkPostInitIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("ManyToOneFromSingleNoteLinkPostInitIntegTest").config(isIntegTestEnabled()) {

        kernel.waitToReachState(WorkspaceStateMarker.DirectoriesAreBeingMonitored)

        val testData =
          testDataProvider.writeTestDataToFileSystem()

        kernel.awaitZeroOutstandingEventsWithMinDelay()

        it("Test that all notes (origin and target) have links matching what was expected") {
          testData.allNotes.forEach { expectedNoteData ->
            val actualNote = kernel.getByIdOrThrow(expectedNoteData.id)
            // assertLinksMatchWhatWasExpected will check both outgoing and incoming links
            // based on the setup in ManyToOneFromSingleNoteTestProvider
            expectedNoteData.assertLinksMatchWhatWasExpected(actualNote)
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        kernelFactoryMethod = thorgKernelForTestsFactory.forWorkspaceDir(testDataProvider.workspaceDir),
      ),
  )
