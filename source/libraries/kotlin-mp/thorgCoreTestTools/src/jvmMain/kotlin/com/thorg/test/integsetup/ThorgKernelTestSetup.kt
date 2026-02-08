package com.thorg.test.integsetup

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.util.time.MainStartTimeMark
import com.asgard.core.util.time.currentMillis
import com.asgard.ssh.SSHKeyPathFactory
import com.asgard.ssh.impl.SSHKeyPathFactoryImpl
import com.thorg.core.Constants
import com.thorg.core.data.core.MachineName
import com.thorg.core.data.core.ThorgUsername
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.config.MarkdownEditorConfig
import com.thorg.core.kernel.lifecycle.init.ThorgKernelBuilder
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.NoOpSingleProcessPerWorkspaceVerifier
import com.thorg.core.orchestration.config.ThorgConfigManager
import com.thorg.core.testing.TestDataCommit
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.core.testing.chaos.chooseMostAggressive
import com.thorg.core.testutil.TF
import com.thorg.core.testutil.setStateTo
import com.thorg.core.testutil.wait
import com.thorg.test.integsetup.ThorgKernelTestSetup.Companion.waitForKernelToReachDesiredStates
import com.thorg.test.integsetup.impl.ThorgKernelForTestsConfig
import com.thorg.test.integsetup.impl.ThorgKernelForTestsImpl
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.TestConstants
import com.thorg.testsetup.data.Copied
import com.thorg.testsetup.data.PreCopied
import com.thorg.testsetup.extensions.forTestWorkspace
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import kotlinx.coroutines.runBlocking
import java.util.concurrent.Callable

val sshKeyPathFactory: SSHKeyPathFactory = SSHKeyPathFactoryImpl()

/** Filter to note names that start with this value */
data class FilterNotesStartWith(
  val value: String,
)

/**
 * Class responsible for making it easier to set up [[ThorgKernel]] for testing.
 *
 * [ThorgKernelSetup Note](thorg://notes/9ht6ufqeiqpmkm8tx9e466d)
 * */
@AnchorPoint("anchor_point.Ivutzm3FZY62RHtOgLvyVitw")
class ThorgKernelTestSetup {
  companion object {
    val out = TF.outFactory.getOutForClass(ThorgKernelTestSetup::class)

    suspend fun startKernelWaitFor(
      testDataCommit: TestDataCommit,
      desiredStatesToMeet: List<WorkspaceStateMarker>,
      testIdentifyingPrefixString: String,
      thorgTestContext: ThorgTestContext,
    ): ThorgKernelForTests {
      val gitDrivenTester = TF.gitDrivenTester("ThorgKernelSetup1_$testIdentifyingPrefixString")
      gitDrivenTester.setStateTo(testDataCommit)
      val directory = DirectoryWorkspace.standard(gitDrivenTester.repoDirectory().path)

      return startKernelWaitFor(
        directory,
        desiredStatesToMeet,
        thorgTestContext = thorgTestContext,
      )
    }

    suspend fun createBrandNewWorkspaceStartKernel(
      statesToWaitFor: List<WorkspaceStateMarker>,
      howManyNotes: Int,
      thorgTestContext: ThorgTestContext,
      thorgKernelForTestConfig: ThorgKernelForTestsConfig = ThorgKernelForTestsConfig(),
      chaosSnail: ChaosSnail = ChaosSnail.standardNoOpSnail(),
      waitForInitialization: Boolean = Constants.Kernel.DEFAULT_WAIT_FOR_INITIALIZATION,
    ): ThorgKernelForTests {
      val createdResponse =
        TestWorkspaceCreator.instance().createNewWorkspaceWith1VaultPopulated(
          "ThorgKernelSetup",
          howManyNotes = howManyNotes,
        )

      return startKernelWaitFor(
        createdResponse.workspace,
        statesToWaitFor,
        thorgTestContext = thorgTestContext,
        thorgKernelForTestConfig = thorgKernelForTestConfig,
        copied = createdResponse.copied,
        preCopied = createdResponse.preCopied,
        chaosSnail = chaosSnail,
        waitForInitialization = waitForInitialization,
      )
    }

    suspend fun createBrandNewWorkspaceStartKernel(
      desiredStatesToMeet: List<WorkspaceStateMarker>,
      filterToNotesThatStartWith: FilterNotesStartWith,
      thorgTestContext: ThorgTestContext,
      thorgKernelForTestConfig: ThorgKernelForTestsConfig = ThorgKernelForTestsConfig(),
    ): ThorgKernelForTests {
      val createdResponse =
        TestWorkspaceCreator.instance().createNewWorkspaceWith1VaultPopulated(
          "ThorgKernelSetup",
          filterNotesStartWith = filterToNotesThatStartWith,
        )

      return startKernelWaitFor(
        createdResponse.workspace,
        desiredStatesToMeet,
        thorgTestContext = thorgTestContext,
        thorgKernelForTestConfig = thorgKernelForTestConfig,
        copied = createdResponse.copied,
      )
    }

    suspend fun startKernelForWorkspaceDir(
      directory: DirectoryWorkspace,
      desiredStatesToMeet: List<WorkspaceStateMarker>,
      thorgTestContext: ThorgTestContext,
      thorgKernelForTestConfig: ThorgKernelForTestsConfig = ThorgKernelForTestsConfig(),
      chaosSnail: ChaosSnail = ChaosSnail.standardNoOpSnail(),
    ): ThorgKernelForTests =
      startKernelWaitFor(
        directory,
        desiredStatesToMeet,
        thorgTestContext = thorgTestContext,
        thorgKernelForTestConfig = thorgKernelForTestConfig,
        chaosSnail = chaosSnail,
      )

    suspend fun createBrandNewWorkspaceStartKernel(
      desiredStatesToMeet: List<WorkspaceStateMarker>,
      testIdentifyingPrefixString: String,
      thorgTestContext: ThorgTestContext,
      thorgKernelForTestConfig: ThorgKernelForTestsConfig = ThorgKernelForTestsConfig(),
      chaosSnail: ChaosSnail = ChaosSnail.standardNoOpSnail(),
      homeThorgDirectory: HomeThorgDirectory? = null,
    ): ThorgKernelForTests {
      val directory =
        TestWorkspaceCreator.instance().createNewWorkspaceWith2Vaults(
          "ThorgKernelSetup2_$testIdentifyingPrefixString",
        )

      return startKernelWaitFor(
        directory,
        desiredStatesToMeet,
        thorgTestContext = thorgTestContext,
        thorgKernelForTestConfig = thorgKernelForTestConfig,
        chaosSnail = chaosSnail,
        homeThorgDirectory = homeThorgDirectory ?: HomeThorgDirectory.forTestWorkspace(directory),
      )
    }

    suspend fun startKernelWaitFor(
      workspaceDir: DirectoryWorkspace,
      desiredStatesToMeet: List<WorkspaceStateMarker>,
      thorgTestContext: ThorgTestContext,
      thorgKernelForTestConfig: ThorgKernelForTestsConfig = ThorgKernelForTestsConfig(),
      copied: Copied? = null,
      preCopied: PreCopied? = null,
      chaosSnail: ChaosSnail = ChaosSnail.standardNoOpSnail(),
      waitForInitialization: Boolean = Constants.Kernel.DEFAULT_WAIT_FOR_INITIALIZATION,
      homeThorgDirectory: HomeThorgDirectory? = null,
    ): ThorgKernelForTests {
      val errorEventListener = InstantiationErrorEventListener()

      val outFactory = TF.outFactory
      val thorgConfigManager = ThorgConfigManager.standard(workspaceDir.thorg.dataDir)

      val actualHomeDir = homeThorgDirectory ?: HomeThorgDirectory.forTestWorkspace(workspaceDir)
      val appRuntime = TestConstants.TEST_APP_RUNTIME
      val dispatcherProvider = thorgTestContext.dispatcherProvider ?: dispatcherProvider(appRuntime)

      val factory =
        ThorgKernelBuilder(
          workspaceDir,
          ThorgUsername("test-username-2"),
          MachineName("test-machine-name-2"),
          MainStartTimeMark.standard(),
          thorgConfigManager = thorgConfigManager,
          outFactory,
          appRuntime,
          homeThorgDirectory = actualHomeDir,
          topCoroutineScope = thorgTestContext.topCoroutineScope,
          eventSystem = thorgTestContext.eventSystem,
          chaosSnail =
            ChaosSnail.chooseMostAggressive(
              chaosSnail,
              thorgTestContext.chaosSnail,
            ),
          eventListeners = listOf(errorEventListener),
          waitForInitialization = waitForInitialization,
          timeProvider = thorgKernelForTestConfig.timeProvider,
          fileWatcherFactory = thorgTestContext.fileWatcherFactory,
          dispatcherProvider = dispatcherProvider,
          visitationHistoryConfig = thorgTestContext.configOverrides.visitationHistoryConfig,
          singleProcessPerWorkspaceVerifier = NoOpSingleProcessPerWorkspaceVerifier.INSTANCE,
          markdownEditorConfig = thorgTestContext.configOverrides.markdownEditorConfig,
          recentlyCreatedNoteTracker = thorgTestContext.configOverrides.recentlyCreatedNoteTracker,
        )

      val kernel = factory.build()

      waitForKernelToReachDesiredStates(desiredStatesToMeet, errorEventListener, kernel)

      return ThorgKernelForTestsImpl(outFactory, kernel, thorgKernelForTestConfig, copied, preCopied)
    }

    fun waitForKernelToReachDesiredStates(
      desiredStatesToMeet: List<WorkspaceStateMarker>,
      errorEventListener: InstantiationErrorEventListener,
      kernel: ThorgKernel,
    ) {
      // TODO: Refactor to use event notification awaiter rather than polling.
      var lastPrintStamp = currentMillis()
      wait(
        pollDelayMillis = 10,
        timeoutSeconds = 180,
        waitDescription = "Waiting workspace to reach states=$desiredStatesToMeet",
      ).failFast(
        "Error instantiation event received",
        Callable {
          if (errorEventListener.event != null) {
            runBlocking {
              out.error("Error instantiation event received: ${errorEventListener.event}")
            }
          }

          errorEventListener.isInstantiationErrorEventReceived
        },
      ).until {
        val now = currentMillis()

        if (now - lastPrintStamp > 1000) {
          runBlocking {
            out.info(
              "Waiting for workspace states $desiredStatesToMeet. " +
                "Current Kernel Achieved States=[${kernel.achievedStates()}]",
            )
          }
          lastPrintStamp = now
        }

        desiredStatesToMeet.all {
          runBlocking {
            kernel.doesWorkspaceStateEncompass(it)
          }
        }
      }
    }
  }
}

fun ThorgKernelForTests.waitToReachState(desiredStateToMeet: WorkspaceStateMarker) {
  this.waitToReachState(listOf(desiredStateToMeet))
}

fun ThorgKernelForTests.waitToReachState(desiredStatesToMeet: List<WorkspaceStateMarker>) {
  val errorListener = InstantiationErrorEventListener()

  waitForKernelToReachDesiredStates(
    desiredStatesToMeet,
    errorListener,
    this,
  )

  if (errorListener.isInstantiationErrorEventReceived) {
    throw IllegalStateException(
      "Error instantiation event received: ${errorListener.event}",
    )
  }
}
