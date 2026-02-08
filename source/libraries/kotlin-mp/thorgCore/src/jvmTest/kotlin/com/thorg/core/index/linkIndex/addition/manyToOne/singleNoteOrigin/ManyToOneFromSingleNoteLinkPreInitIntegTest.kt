package com.thorg.core.index.linkIndex.addition.manyToOne.singleNoteOrigin

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.describeSpec.thorgKernelForTestsFactory
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.common.runBlocking

private val howManyLinksInOriginNote = 500

private val testData =
  runBlocking {
    ManyToOneFromSingleNoteTestProvider
      .standard(howManyLinks = howManyLinksInOriginNote)
      .writeTestDataToFileSystem()
  }

/**
 * Integration test for a many-to-one link scenario where multiple link syntaxes
 * within a single origin note all point to the same target note.
 * This test verifies that links are correctly established and identified when the
 * workspace is prepared *before* the Thorg kernel initializes.
 */
@OptIn(ExperimentalKotest::class)
class ManyToOneFromSingleNoteLinkPreInitIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("ManyToOneFromSingleNoteLinkPreInitIntegTest").config(isIntegTestEnabled()) {
        // For PreInit (or OnInit) tests, the workspace (notes and links)
        // is fully prepared on the file system before the kernel starts.
        // Therefore, there's no need to wait for directory monitoring or
        // for outstanding events to settle post-initialization.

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
        // The kernel is initialized with the workspace directory
        // that has already been populated by the testDataProvider.
        kernelFactoryMethod = thorgKernelForTestsFactory.forWorkspaceDir(testData.workspaceDir),
      ),
  )
