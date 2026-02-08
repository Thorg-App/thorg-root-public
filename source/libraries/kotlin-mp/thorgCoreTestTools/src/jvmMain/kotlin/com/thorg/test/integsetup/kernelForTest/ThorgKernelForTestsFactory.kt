package com.thorg.test.integsetup.kernelForTest

import com.asgard.core.file.Directory
import com.asgard.core.util.uuidFactory
import com.thorg.core.Constants
import com.thorg.core.Constants.TestConstants.Delay
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.kernel.config.MarkdownEditorConfig
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.core.visitHistory.RecentlyCreatedNoteTracker
import com.thorg.core.visitHistory.VisitationHistoryConfig
import com.thorg.core.visitHistory.impl.NoOpRecentlyCreatedNoteTracker
import com.thorg.core.visitHistory.impl.RecentlyCreatedNoteTrackerImpl
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.test.integsetup.FilterNotesStartWith
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.impl.ThorgKernelForTestsConfig
import com.thorg.testsetup.extensions.forTestWorkspace
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests

data class ConfigOverrides(
  val visitationHistoryConfig: VisitationHistoryConfig =
    VisitationHistoryConfigImpl(
      minVisitationMillis = 3000L,
      autoUnfocusTtlMillis = 180_000L,
    ),
  val markdownEditorConfig: MarkdownEditorConfig = MarkdownEditorConfig(),
  /**
   * Tracker for recently created notes. By default uses [NoOpRecentlyCreatedNoteTracker]
   * so that tests don't get affected by the "recently created" threshold override behavior.
   *
   * Use [RecentlyCreatedNoteTrackerImpl.create] for tests that specifically want to test
   * the recently created note threshold override behavior.
   */
  val recentlyCreatedNoteTracker: RecentlyCreatedNoteTracker = NoOpRecentlyCreatedNoteTracker(),
)

class ThorgKernelForTestsFactory private constructor() {
  companion object {
    fun standard(): ThorgKernelForTestsFactory = ThorgKernelForTestsFactory()
  }

  fun forWorkspaceDir(
    workspaceDir: Directory,
    chaosSnail: ChaosSnail = ChaosSnail.standardNoOpSnail(),
  ): suspend (thorgTestContext: ThorgTestContext) -> ThorgKernelForTests =
    { thorgTestContext: ThorgTestContext ->
      val kernel =
        ThorgKernelTestSetup.startKernelForWorkspaceDir(
          directory = DirectoryWorkspace.standard(workspaceDir),
          desiredStatesToMeet = listOf(WorkspaceStateMarker.SearchIsReady),
          thorgTestContext = thorgTestContext,
          chaosSnail = chaosSnail,
        )
      kernel
    }

  fun default(): suspend (thorgTestContext: ThorgTestContext) -> ThorgKernelForTests =
    { thorgTestContext: ThorgTestContext ->
      val directory = thorgTestContext.directoryWorkspace

      val homeThorgDirectory = HomeThorgDirectory.forTestWorkspace(directory)

      val kernel =
        ThorgKernelTestSetup.Companion.startKernelWaitFor(
          directory,
          desiredStatesToMeet = listOf(WorkspaceStateMarker.SearchIsReady),
          thorgTestContext = thorgTestContext,
          homeThorgDirectory = homeThorgDirectory,
        )

      kernel
    }

  /** @package howManyNonRootNotes root.md note will be added on to the number of
   *           notes you receive in the test workspace. So if you ask for 100 notes
   *           you will actually get 101. */
  fun withHowManyNotes(
    howManyNonRootNotes: Int,
    statesToWaitFor: List<WorkspaceStateMarker> = listOf(WorkspaceStateMarker.SearchIsReady),
    chaosSnail: ChaosSnail = ChaosSnail.standardNoOpSnail(),
    waitForInitialization: Boolean = Constants.Kernel.DEFAULT_WAIT_FOR_INITIALIZATION,
  ): suspend (thorgTestContext: ThorgTestContext) -> ThorgKernelForTests =
    { thorgTestContext: ThorgTestContext ->
      val kernel =
        ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
          statesToWaitFor,
          howManyNotes = howManyNonRootNotes,
          thorgTestContext = thorgTestContext,
          chaosSnail = chaosSnail,
          waitForInitialization = waitForInitialization,
        )

      kernel
    }

  fun filteredToNotesThatStartWith(startWith: FilterNotesStartWith): suspend (thorgTestContext: ThorgTestContext) -> ThorgKernelForTests =
    { thorgTestContext: ThorgTestContext ->
      val kernel =
        ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
          listOf(WorkspaceStateMarker.SearchIsReady),
          filterToNotesThatStartWith = startWith,
          thorgTestContext = thorgTestContext,
        )

      kernel
    }

  fun forEnduranceTests(): suspend (thorgTestContext: ThorgTestContext) -> ThorgKernelForTests =
    { thorgTestContext: ThorgTestContext ->
      val kernel =
        ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
          listOf(WorkspaceStateMarker.SearchIsReady),
          uuidFactory().randomUUID(),
          thorgTestContext = thorgTestContext,
          thorgKernelForTestConfig =
            ThorgKernelForTestsConfig(
              delayDurationPriorToSettleCheck = Delay.FOR_EVENT_SYSTEM_TO_RECEIVE_FILE_CHANGE_EVENT_IN_ENDURANCE_TEST,
            ),
        )
      kernel
    }
}
