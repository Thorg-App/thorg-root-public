package com.thorg.core.index.linkIndex.addition.manyToOne.multipleNoteOrigins

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.describeSpec.thorgKernelForTestsFactory
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.test.integsetup.waitToReachState
import io.kotest.common.ExperimentalKotest
import io.kotest.common.runBlocking

private val howManyOriginNotes = 500

private val testDataProvider =
  runBlocking {
    ManyToOneMultipleNotesTestProvider.standard(howManyOriginNotes = howManyOriginNotes)
  }

/**
 * [Many links pointing to One note.](thorg://notes/g0tyvlwrw9u6m9cnh2vr6v2)
 * From multiple notes to a single target note.
 * */
@OptIn(ExperimentalKotest::class)
class ManyToOneFromMultipleNotesLinkPostInitIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("ManyToOneFromMultipleNotesLinkPostInitIntegTest").config(isIntegTestEnabled()) {

        kernel.waitToReachState(WorkspaceStateMarker.DirectoriesAreBeingMonitored)

        val testData = testDataProvider.writeTestDataToFileSystem()
        testData.emitModifiedEventsToKernel(kernel)

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        it("Test that all match expected") {
          testData.allNotes.forEach {
            val actual = kernel.getByIdOrThrow(it.id)

            it.assertLinksMatchWhatWasExpected(actual)
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        kernelFactoryMethod = thorgKernelForTestsFactory.forWorkspaceDir(testDataProvider.workspaceDir),
      ),
  )
