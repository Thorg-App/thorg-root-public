package com.thorg.test.integsetup.kernelForTest

import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.file.watcher.FileWatcherFactory
import com.asgard.core.file.watcher.RealFileWatcherFactory
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.for_tests.testout.TestOutManager
import com.asgard.core.out.impl.for_tests.testout.TestOutManagerStatic
import com.asgard.core.platform.AppRuntime
import com.asgard.core.threading.extensions.namedChildScope
import com.asgard.core.threading.scope.TopCoroutineScope
import com.asgard.core.util.uuidFactory
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.impl.EventSystemImpl
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.test.integsetup.TestWorkspaceCreator

/** Extra context for setup of Thorg Kernel */
data class ThorgTestContext(
  val testOutManager: TestOutManager = TestOutManagerStatic.getInstance(),
  val outFactory: OutFactory = testOutManager.outFactory,
  val topCoroutineScope: TopCoroutineScope =
    TopCoroutineScope.Companion.default(dispatcherProvider(AppRuntime.JVM_NON_MOBILE), outFactory),
  val eventSystem: EventSystem =
    EventSystemImpl(outFactory, topCoroutineScope.namedChildScope("EventSystem")),
  /**
   * At one point I had an action item to look into switching this into FakeFileWatcherFactory as default
   * for the tests. However, by the default RealFileWatcherFactory we are closer to the real world
   * scenario of wire up. Hence, it is more likely to catch some odd edge cases by having a real
   * file watcher factory as default in the context. */
  val fileWatcherFactory: FileWatcherFactory = RealFileWatcherFactory(),
  val chaosSnail: ChaosSnail = ChaosSnail.Companion.standardNoOpSnail(),
  val directoryWorkspace: DirectoryWorkspace =
    TestWorkspaceCreator.Companion.instance().createNewWorkspaceWith2Vaults(
      "ThorgKernelSetup2_${uuidFactory().randomUUID()}",
    ),
  val dispatcherProvider: DispatcherProvider? = null,
  val configOverrides: ConfigOverrides = ConfigOverrides(),
  val afterTestLogLevelVerifyConfig: AfterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DEFAULT,
) {
  companion object {
    fun empty(): ThorgTestContext = ThorgTestContext()
  }

  // Custom copy method that always creates a new scope
  fun copyWithNewScope(
    fileWatcherFactory: FileWatcherFactory = this.fileWatcherFactory,
    chaosSnail: ChaosSnail = this.chaosSnail,
  ): ThorgTestContext {
    val newTopCoroutineScope = TopCoroutineScope.Companion.default(dispatcherProvider(AppRuntime.JVM_NON_MOBILE), this.outFactory)
    return ThorgTestContext(
      topCoroutineScope = newTopCoroutineScope,
      eventSystem = EventSystemImpl(this.outFactory, newTopCoroutineScope.namedChildScope("EventSystem")),
      fileWatcherFactory = fileWatcherFactory,
      chaosSnail = chaosSnail,
    )
  }
}
