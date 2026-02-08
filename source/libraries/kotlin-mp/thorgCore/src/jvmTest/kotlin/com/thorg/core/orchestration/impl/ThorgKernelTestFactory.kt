package com.thorg.core.orchestration.impl

import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.threading.extensions.namedChildScope
import com.asgard.core.threading.scope.TopCoroutineScope
import com.asgard.core.util.time.MainStartTimeMark
import com.thorg.core.Constants
import com.thorg.core.data.core.MachineName
import com.thorg.core.data.core.ThorgUsername
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.core.kernel.lifecycle.init.ThorgKernelBuilder
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.NoOpSingleProcessPerWorkspaceVerifier
import com.thorg.core.markdown.shallowParse.NoteShallowParserL2Factory
import com.thorg.core.markdown.shallowParse.RealNoteShallowParserL2Factory
import com.thorg.core.orchestration.config.ThorgConfigManager
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.impl.EventSystemImpl
import com.thorg.core.testutil.TF
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.test.integsetup.impl.ThorgKernelForTestsImpl
import com.thorg.test.integsetup.kernelForTest.ThorgKernelForTestsFactory
import com.thorg.testsetup.TestConstants.Companion.TEST_APP_RUNTIME
import com.thorg.testsetup.extensions.forTestWorkspace
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests

/**
 * TODO: consolidate with [ThorgKernelForTestsFactory]
 * */
class ThorgKernelTestFactory {
  companion object {
    suspend fun createStartedKernel(
      workspaceDir: DirectoryWorkspace,
      eventListeners: List<EventListener> = listOf(),
      waitForInitialization: Boolean = Constants.Kernel.DEFAULT_WAIT_FOR_INITIALIZATION,
      noteShallowParserL2Factory: NoteShallowParserL2Factory = RealNoteShallowParserL2Factory(),
    ): ThorgKernelForTests {
      val appRuntime = TEST_APP_RUNTIME
      val dispatcherProvider = dispatcherProvider(appRuntime)
      val topCoroutineScope = TopCoroutineScope.default(dispatcherProvider, TF.outFactory)
      val eventSystem = EventSystemImpl(TF.outFactory, topCoroutineScope.namedChildScope("EventSystem"))

      val factory =
        ThorgKernelBuilder(
          workspaceDir,
          ThorgUsername("kernel-factory-test-username-val"),
          MachineName("machine-name"),
          MainStartTimeMark.standard(),
          ThorgConfigManager.standard(workspaceDir.thorg.dataDir),
          TF.outFactory,
          appRuntime,
          homeThorgDirectory = HomeThorgDirectory.forTestWorkspace(workspaceDir),
          topCoroutineScope = topCoroutineScope,
          eventSystem = eventSystem,
          eventListeners = eventListeners,
          waitForInitialization = waitForInitialization,
          timeProvider = TF.realTimeProvider,
          noteShallowParserL2Factory = noteShallowParserL2Factory,
          dispatcherProvider = dispatcherProvider,
          visitationHistoryConfig =
            VisitationHistoryConfigImpl(
              minVisitationMillis = 3000,
              autoUnfocusTtlMillis = 180_000,
            ),
          singleProcessPerWorkspaceVerifier = NoOpSingleProcessPerWorkspaceVerifier.INSTANCE,
        )

      val kernel = factory.build()

      return ThorgKernelForTestsImpl(TF.outFactory, kernel)
    }
  }
}
