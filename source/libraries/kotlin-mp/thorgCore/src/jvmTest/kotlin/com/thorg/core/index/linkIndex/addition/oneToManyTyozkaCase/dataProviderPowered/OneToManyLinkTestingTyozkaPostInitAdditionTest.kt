package com.thorg.core.index.linkIndex.addition.oneToManyTyozkaCase.dataProviderPowered

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.testutil.extensions.notifyKernelAsFilesModifiedToKernel
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.describeSpec.thorgKernelForTestsFactory
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.test.integsetup.waitToReachState
import io.kotest.common.ExperimentalKotest
import io.kotest.common.runBlocking

private val howManyTargetNotes = 500
private val testDataProvider =
  runBlocking {
    TyozkaTestDataProvider.standard(howManyTargetNotes = howManyTargetNotes)
  }

@OptIn(ExperimentalKotest::class)
class OneToManyLinkTestingTyozkaPostInitAdditionTest :
  ThorgKernelDescribeSpec(
    {
      describe("LinkTestingTyozkaOnInitIntegTest").config(isIntegTestEnabled()) {

        kernel.waitToReachState(WorkspaceStateMarker.DirectoriesAreBeingMonitored)

        val testData =
          testDataProvider
            .writeTyozkaTestDataToFileSystem()

        testData.allNotes.notifyKernelAsFilesModifiedToKernel(kernel)

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        it("Sanity check origin note") {
          testData.sanityCheckOrigin()
        }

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
