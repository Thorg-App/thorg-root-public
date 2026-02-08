package com.thorg.core.data.impl

import com.asgard.testTools.AsgardKoTestRunner
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.Note
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.index.searchIndex.SearchRequestProcessor
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.testExtensions.shouldHaveOnlyTheFollowingNoteNames
import com.thorg.core.testing.TestDataCommit
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.extensions.assertContainsNoteWithName
import com.thorg.testsetup.extensions.shouldHaveNoteNames
import com.thorg.testsetup.extensions.shouldHaveSize

fun main(args: Array<String>) {
  AsgardKoTestRunner.run(AbstractNoteTest::class)
}

private lateinit var thorgKernel: ThorgKernel

class AbstractNoteTest :
  AsgardDescribeSpec({

    suspend fun verifyChildrenTestData(searchProcessor: SearchRequestProcessor) {
      val noteBundle = searchProcessor.lookupIgnoreCase("^test-data.children").noteBundle
      noteBundle.shouldHaveSize(4)
      noteBundle.shouldHaveNoteNames(
        listOf(
          "test-data.children",
          "test-data.children.real-child-1",
          "test-data.children.real-child-2",
          "test-data.children.stub-child-1.grand-child",
        ),
      )
    }

    afterSpec {
      if (::thorgKernel.isInitialized) {
        thorgKernel.close()
      }
    }

    describe("AbstractNote tests").config(enabledIf = { isIntegTestEnabled() }) {
      thorgKernel =
        ThorgKernelTestSetup.startKernelWaitFor(
          TestDataCommit.THORG_VAULT_PRIVATE_WITHOUT_ASSETS_MODIFIED_FOR_TESTS_1,
          listOf(WorkspaceStateMarker.SearchIsReady, WorkspaceStateMarker.LookupIsReady),
          "AbstractNoteTest",
          thorgTestContext = ThorgTestContext.empty(),
        )
      val searchProcessor = thorgKernel.workspace().searchProcessor()

      /** Some of the children tests are done in [ThorgKernel] testing, but we should move most
       * of the testing to the unit test of the class where the method is defined for
       * easier to find tests.*/
      describe("children() tests") {
        verifyChildrenTestData(searchProcessor)

        val parent = searchProcessor.getOneAndOnlyByName("test-data.children")

        it("should have all children including stub child, but not real grandchild") {
          parent.children().shouldHaveOnlyTheFollowingNoteNames(
            "test-data.children.real-child-1",
            "test-data.children.real-child-2",
            "test-data.children.stub-child-1",
          )
        }
      }
    }
  })

private suspend fun SearchRequestProcessor.getOneAndOnlyByName(noteName: String): Note {
  val noteBundle = this.lookupIgnoreCase("^$noteName$").noteBundle
  noteBundle.shouldHaveSize(1)
  noteBundle.assertContainsNoteWithName(noteName)
  return noteBundle.asNotes().first()
}
