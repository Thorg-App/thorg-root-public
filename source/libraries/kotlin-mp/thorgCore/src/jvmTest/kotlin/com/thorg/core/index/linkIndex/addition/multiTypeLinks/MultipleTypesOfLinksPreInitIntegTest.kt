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

// Create test data before kernel init
private val testDataProvider =
  runBlocking {
    MultipleTypesOfLinksTestProvider.standard()
  }

private val testData =
  runBlocking {
    testDataProvider.writeTestDataToFileSystem()
  }

@OptIn(ExperimentalKotest::class)
class MultipleTypesOfLinksPreInitIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("MultipleTypesOfLinksPreInitIntegTest").config(isIntegTestEnabled()) {
        kernel.waitToReachState(WorkspaceStateMarker.DirectoriesAreBeingMonitored)
        kernel.awaitZeroOutstandingEventsWithMinDelay()

        it("Test that all notes (origin and target) have links matching what was expected") {
          testData.allNotes.forEach { expectedNoteData ->
            val actualNote = kernel.getByIdOrThrow(expectedNoteData.id)
            // This will check both outgoing (from origin) and incoming (to target) links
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
