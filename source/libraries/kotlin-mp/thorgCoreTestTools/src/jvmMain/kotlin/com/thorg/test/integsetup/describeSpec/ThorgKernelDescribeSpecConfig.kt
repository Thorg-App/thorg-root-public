package com.thorg.test.integsetup.describeSpec

import com.asgard.core.util.time.RealTimeProvider
import com.asgard.core.util.time.TimeProvider
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.thorg.core.Constants
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.test.integsetup.FilterNotesStartWith
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import kotlin.time.Duration

/**
 * Configuration object for [[ThorgKernelDescribeSpec]].
 *
 * @param kernelFactoryMethod Factory method that will be used to initialize kernel at the
 *                            beginning of the spec. Defaults to an empty new workspace that is ready
 *                            for search.
 * @param delayAfterThorgKernelClose delay to happen in [[ThorgKernelDescribeSpec.afterSpec]] after
 *                                   [[com.asgard.core.lifecycle.AsgardCloseable.close]] before [[io.kotest.core.spec.Spec.afterSpec]] processing.
 *                                   Main use case is to give time for background issues to emit logs.
 * @param asgardDescribeSpecConfig Configuration for parent object of [[com.asgard.testTools.describe_spec.AsgardDescribeSpec]].
 * */
data class ThorgKernelDescribeSpecConfig(
  val thorgTestContext: ThorgTestContext = ThorgTestContext.empty(),
  val kernelFactoryMethod: suspend (thorgTestContext: ThorgTestContext) -> ThorgKernelForTests = DEFAULT_KERNEL_FACTORY_METHOD,
  val asgardDescribeSpecConfig: AsgardDescribeSpecConfig = thorgTestContext.performCopyOfAsgardConfig(
    AsgardDescribeSpecConfig.FOR_INTEG_TEST
  ),
  val delayAfterThorgKernelClose: Duration? = null,
  val timeProvider: TimeProvider = RealTimeProvider(),
) {
  companion object {
    val DEFAULT_KERNEL_FACTORY_METHOD: suspend (thorgTestContext: ThorgTestContext) -> ThorgKernelForTests =
      thorgKernelForTestsFactory.default()

    val KERNEL_FACTORY_METHOD_FOR_ENDURANCE_TEST: suspend (thorgTestContext: ThorgTestContext) -> ThorgKernelForTests =
      thorgKernelForTestsFactory.forEnduranceTests()

    fun forLoadTest(
      kernelFactoryMethod: (suspend (thorgTestContext: ThorgTestContext) -> ThorgKernelForTests) = DEFAULT_KERNEL_FACTORY_METHOD,
      thorgTestContext: ThorgTestContext = ThorgTestContext.Companion.empty(),
    ): ThorgKernelDescribeSpecConfig =
      ThorgKernelDescribeSpecConfig(
        thorgTestContext = thorgTestContext,
        kernelFactoryMethod = kernelFactoryMethod,
        asgardDescribeSpecConfig = thorgTestContext.performCopyOfAsgardConfig(AsgardDescribeSpecConfig.FOR_LOAD_TEST)
      )


    fun forIntegTestPrepopulated(
      howManyNonRootNotes: Int,
      statesToWaitFor: List<WorkspaceStateMarker> =
        listOf(
          WorkspaceStateMarker.SearchIsReady,
        ),
      chaosSnail: ChaosSnail = ChaosSnail.Companion.standardNoOpSnail(),
      waitForInitialization: Boolean = Constants.Kernel.DEFAULT_WAIT_FOR_INITIALIZATION,
      thorgTestContext: ThorgTestContext = ThorgTestContext.empty(),
    ): ThorgKernelDescribeSpecConfig {
      val kernelFactoryMethod =
        thorgKernelForTestsFactory.withHowManyNotes(
          howManyNonRootNotes,
          statesToWaitFor,
          chaosSnail,
          waitForInitialization = waitForInitialization,
        )

      return ThorgKernelDescribeSpecConfig(
        thorgTestContext = thorgTestContext,
        kernelFactoryMethod = kernelFactoryMethod,
      )
    }

    fun forIntegTestPrepopulated(startWith: FilterNotesStartWith): ThorgKernelDescribeSpecConfig {
      val kernelFactoryMethod =
        thorgKernelForTestsFactory.filteredToNotesThatStartWith(
          startWith,
        )

      return ThorgKernelDescribeSpecConfig(
        kernelFactoryMethod = kernelFactoryMethod,
      )
    }

    fun forIntegTestForWorkspace(
      workspaceDir: DirectoryWorkspace,
      chaosSnail: ChaosSnail = ChaosSnail.Companion.standardNoOpSnail(),
    ) = forIntegTest(
      kernelFactoryMethod =
        thorgKernelForTestsFactory.forWorkspaceDir(
          workspaceDir,
          chaosSnail,
        ),
    )

    fun forIntegTest(
      kernelFactoryMethod: (suspend (thorgTestContext: ThorgTestContext) -> ThorgKernelForTests) = DEFAULT_KERNEL_FACTORY_METHOD,
      timeProvider: TimeProvider = RealTimeProvider(),
      thorgTestContext: ThorgTestContext = ThorgTestContext.Companion.empty(),
      asgardDescribeSpecConfig: AsgardDescribeSpecConfig = thorgTestContext.performCopyOfAsgardConfig(
        AsgardDescribeSpecConfig.FOR_INTEG_TEST,
      ),
    ): ThorgKernelDescribeSpecConfig =
      ThorgKernelDescribeSpecConfig(
        thorgTestContext = thorgTestContext,
        kernelFactoryMethod = kernelFactoryMethod,
        asgardDescribeSpecConfig = asgardDescribeSpecConfig,
        timeProvider = timeProvider,
      )


    fun forEnduranceTest(
      kernelFactoryMethod: (
      suspend (thorgTestContext: ThorgTestContext) -> ThorgKernelForTests) = KERNEL_FACTORY_METHOD_FOR_ENDURANCE_TEST,
      thorgTestContext: ThorgTestContext = ThorgTestContext.Companion.empty(),

      ): ThorgKernelDescribeSpecConfig =
      ThorgKernelDescribeSpecConfig(
        kernelFactoryMethod = kernelFactoryMethod,
        thorgTestContext = thorgTestContext,
        asgardDescribeSpecConfig = thorgTestContext.performCopyOfAsgardConfig(
          AsgardDescribeSpecConfig.FOR_ENDURANCE_TEST,
        )
      )
  }
}


private fun ThorgTestContext.performCopyOfAsgardConfig(
  config: AsgardDescribeSpecConfig,
): AsgardDescribeSpecConfig =
  config.copy(
    testOutManager = this.testOutManager,
    afterTestLogLevelVerifyConfig = this.afterTestLogLevelVerifyConfig
  )

