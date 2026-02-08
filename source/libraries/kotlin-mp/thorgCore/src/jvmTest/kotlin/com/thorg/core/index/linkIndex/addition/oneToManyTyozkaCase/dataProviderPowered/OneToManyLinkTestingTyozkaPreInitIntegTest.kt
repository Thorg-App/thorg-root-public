package com.thorg.core.index.linkIndex.addition.oneToManyTyozkaCase.dataProviderPowered

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.describeSpec.thorgKernelForTestsFactory
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.common.runBlocking

private val howManyTargetNotes = 500

private val testData =
  runBlocking {
    TyozkaTestDataProvider
      .standard(howManyTargetNotes = howManyTargetNotes)
      .writeTyozkaTestDataToFileSystem()
  }

@OptIn(ExperimentalKotest::class)
class OneToManyLinkTestingTyozkaPreInitIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("OneToManyLinkTestingTyozkaPreInitIntegTest").config(isIntegTestEnabled()) {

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
        kernelFactoryMethod = thorgKernelForTestsFactory.forWorkspaceDir(testData.workspaceDir),
      ),
  )
