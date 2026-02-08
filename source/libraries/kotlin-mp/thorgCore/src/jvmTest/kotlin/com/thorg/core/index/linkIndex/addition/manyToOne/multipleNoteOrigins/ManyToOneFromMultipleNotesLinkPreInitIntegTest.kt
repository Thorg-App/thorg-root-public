package com.thorg.core.index.linkIndex.addition.manyToOne.multipleNoteOrigins

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.common.runBlocking

private val howManyOriginNotes = 500

private val testData =
  runBlocking {
    ManyToOneMultipleNotesTestProvider
      .standard(howManyOriginNotes = howManyOriginNotes)
      .writeTestDataToFileSystem()
  }

/**
 * [Many links pointing to One note.](thorg://notes/g0tyvlwrw9u6m9cnh2vr6v2)
 * From multiple notes to a single target note.
 * This test checks the scenario where links are established prior to kernel initialization.
 * */
@OptIn(ExperimentalKotest::class)
class ManyToOneFromMultipleNotesLinkPreInitIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("ManyToOneFromMultipleNotesLinkPreInitIntegTest").config(isIntegTestEnabled()) {
        // For OnInit tests, the workspace is prepared before the kernel starts.
        // Thus, no need to wait for directory monitoring or outstanding events.

        it("Test that all match expected") {
          testData.allNotes.forEach { expectedNoteData ->
            val actualNote = kernel.getByIdOrThrow(expectedNoteData.id)
            expectedNoteData.assertLinksMatchWhatWasExpected(actualNote)
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(
        testData.workspaceDir,
      ),
  )
