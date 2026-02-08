package com.thorg.core.index.linkIndex.addition.multiTypeLinks

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.describeSpec.thorgKernelForTestsFactory
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.test.integsetup.waitToReachState
import io.kotest.common.ExperimentalKotest
import kotlinx.coroutines.runBlocking

private val testDataProvider =
  runBlocking {
    MultipleTypesOfLinksTestProvider.standard()
  }

@OptIn(ExperimentalKotest::class)
class MultipleTypesOfLinksPostInitIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("MultipleTypesOfLinksPostInitIntegTest").config(isIntegTestEnabled()) {

        kernel.waitToReachState(WorkspaceStateMarker.DirectoriesAreBeingMonitored)

        // Create test data after kernel is initialized
        val testData =
          testDataProvider.writeTestDataToFileSystem()

        kernel.awaitZeroOutstandingEventsWithMinDelay()

        it("Test that all notes (origin and target) have links matching what was expected") {
          testData.allNotes.forEach { expectedNoteData ->
            val actualNote = kernel.getByIdOrThrow(expectedNoteData.id)
            // This will check both outgoing (from origin) and incoming (to target) links
            // Origin note should have 2 outgoing links to the target (wiki and embed)
            // Target note should have 2 incoming links from the origin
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
