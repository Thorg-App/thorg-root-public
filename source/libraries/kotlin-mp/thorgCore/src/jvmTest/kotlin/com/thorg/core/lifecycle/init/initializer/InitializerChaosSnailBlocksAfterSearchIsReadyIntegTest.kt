package com.thorg.core.lifecycle.init.initializer

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.TODO
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.testing.chaos.ChaosSnail.InteractionPoint.InInitializationAfterSearchIndexReadyBeforeDirectoriesMonitored
import com.thorg.core.testutil.TF
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.waitToReachState
import com.thorg.testsetup.chaos.BlockUntilReleasedSnail
import com.thorg.testsetup.data.id
import com.thorg.testsetup.extensions.shouldContain
import com.thorg.testsetup.extensions.shouldNotContain
import io.kotest.common.ExperimentalKotest

private val chaosSnail =
  BlockUntilReleasedSnail.standard(
    listOf(InInitializationAfterSearchIndexReadyBeforeDirectoriesMonitored),
    outFactory = TF.outFactory,
  )

private val DIR_FINAL_MONITORING_MARKER =
  WorkspaceStateMarker.DirectoriesAreBeingMonitored

/**
 * In this test we emulate a file change that occurs after search is ready
 * but before the directories are fully monitored.
 *
 * To emulate the user editing a file while Thorg is starting up.
 *
 * What we want: The edited file that was being edited during initialization
 * to make it into search.
 *
 * What we get at the time of creating this test: the edits made during this gap
 * will not make it into search index. For now we will disable this test
 * through the [TODO.ENABLE_TEST_OF_FILE_CHANGES_DURING_INITIALIZATION]],
 * and circle back to this case.
 * */
@OptIn(ExperimentalKotest::class)
class InitializerChaosSnailBlocksAfterSearchIsReadyIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe(
        "InitializerIntegTest",
      ).config(TODO.ENABLE_TEST_OF_FILE_CHANGES_DURING_INITIALIZATION && isIntegTestEnabled()) {

        it("[InitializerIntegTest] - 1") {
          kernel.achievedStates().shouldContain(WorkspaceStateMarker.SearchIsReady)
          kernel.achievedStates().shouldNotContain(DIR_FINAL_MONITORING_MARKER)

          val testNote = kernel.copiedBeforeInit!!.searchTestNotes.first()

          // Sanity check starting assumptions
          kernel.asserter.assertSearchableById(testNote.id())
          kernel.asserter.assertNotSearchableByReverseId(testNote)

          // Copy before releasing the SNAIL.
          kernel.preCopiedBeforeInit!!.appendedReverseId.copyToDestinationDirectory()

          // Release then SNAIL which will allow background initialization to finish.
          chaosSnail.releaseAllInteractionPoints()

          // Wait for the background initialization to finish.
          kernel.waitToReachState(DIR_FINAL_MONITORING_MARKER)

          // Make sure no events are still in the system.
          kernel.awaitZeroOutstandingEventsWithMinDelay()

          // Now we should be able to search by reverse ID that was added after
          // search is ready but before directories are fully monitored.
          kernel.asserter.assertSearchableByReversedID(testNote)
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestPrepopulated(
        10,
        listOf(WorkspaceStateMarker.SearchIsReady),
        chaosSnail = chaosSnail,
        waitForInitialization = false,
      ),
  )
