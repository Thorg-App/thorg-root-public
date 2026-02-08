package com.thorg.core.index.descendents

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.graph.traverserL1.data.DescendentsRequest
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.data.id
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldContain

@OptIn(ExperimentalKotest::class)
class GetDescendentsPostAdditionIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(GetDescendentsPostAdditionIntegTest::class)

      describe("GetDescendentsPostAdditionIntegTest").config(isIntegTestEnabled()) {

        it("GetDescendents after adding a new descendent should contain the new descendent.") {
          val testNote = kernel.copiedBeforeInit!!.searchTestNotes.first()
          val newDescendentName = testNote.noteName + ".new-descendent"
          kernel.createNewNote(newDescendentName)

          kernel.awaitZeroOutstandingEventsWithMinDelay()

          val descendents =
            kernel.workspace().traverser().descendents(
              DescendentsRequest(
                testNote.id(),
              ),
            )

          descendents.descendentsDFS.map { it.noteNameOriginalCase } shouldContain newDescendentName
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestPrepopulated(5),
  )
