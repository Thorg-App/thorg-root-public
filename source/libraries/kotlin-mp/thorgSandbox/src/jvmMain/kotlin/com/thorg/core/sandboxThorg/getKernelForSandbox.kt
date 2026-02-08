package com.thorg.core.sandboxThorg

import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.file.lock.PidWritingProcessFileLock
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutFactory
import com.asgard.core.platform.AppRuntime
import com.asgard.core.threading.extensions.namedChildScope
import com.asgard.core.threading.scope.TopCoroutineScope
import com.asgard.core.util.time.MainStartTimeMark
import com.asgard.core.util.time.RealTimeProvider
import com.thorg.core.data.core.MachineName
import com.thorg.core.data.core.ThorgUsername
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.core.data.environment.directories.server.serverDir
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.lifecycle.init.ThorgKernelBuilder
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.impl.PidFileLockingVerifier
import com.thorg.core.orchestration.config.ThorgConfigManager
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.impl.EventSystemImpl
import com.thorg.core.sandboxThorg.impl.getOutFactoryForDemoBlocking
import com.thorg.core.sandboxThorg.impl.getWorkspaceDir
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl

suspend fun getKernelForSandbox(
  mainStartTimeMark: MainStartTimeMark = MainStartTimeMark.standard(),
  typeOfWorkspaceDirForDemo: TypeOfWorkspaceDirForDemo = TypeOfWorkspaceDirForDemo.YourOwnWorkspace,
  outFactory: OutFactory = getOutFactoryForDemoBlocking(LogLevel.INFO),
  eventListeners: List<EventListener> = listOf(),
): ThorgKernel {
  val workspaceDir =
    getWorkspaceDir(
      typeOfWorkspaceDirForDemo,
    )

  return getKernelForSandbox(workspaceDir, mainStartTimeMark, outFactory, eventListeners)
}

suspend fun getKernelForSandbox(
  workspaceDir: DirectoryWorkspace,
  mainStartTimeMark: MainStartTimeMark = MainStartTimeMark.standard(),
  outFactory: OutFactory = getOutFactoryForDemoBlocking(LogLevel.INFO),
  eventListeners: List<EventListener> = listOf(),
): ThorgKernel {
  val appRuntime = AppRuntime.JVM_NON_MOBILE
  val dispatcherProvider = dispatcherProvider(appRuntime)

  val homeThorgDirectory = HomeThorgDirectory.forCurrentUserOnDesktop()

  // Configure gitignore for the home Thorg directory to prevent accidental commits
  homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)

  val topCoroutineScope = TopCoroutineScope.default(dispatcherProvider, outFactory)
  val eventSystem = EventSystemImpl(outFactory, topCoroutineScope.namedChildScope("EventSystem"))

  val factory =
    ThorgKernelBuilder(
      workspaceDir,
      ThorgUsername("sandbox-username"),
      MachineName("sandbox-machine-name"),
      mainStartTimeMark,
      ThorgConfigManager.Companion.standard(workspaceDir.thorg.dataDir),
      outFactory,
      appRuntime,
      homeThorgDirectory = homeThorgDirectory,
      topCoroutineScope = topCoroutineScope,
      eventSystem = eventSystem,
      eventListeners = eventListeners,
      timeProvider = RealTimeProvider(),
      dispatcherProvider = dispatcherProvider,
      visitationHistoryConfig =
        VisitationHistoryConfigImpl(
          minVisitationMillis = 3000,
          autoUnfocusTtlMillis = 180_000,
        ),
      singleProcessPerWorkspaceVerifier =
        PidFileLockingVerifier(
          PidWritingProcessFileLock(
            outFactory,
            workspaceDir.thorg.tmp.serverDir.instanceDir.pidFile.file.path,
          ),
        ),
    )

  val kernel = factory.build()

  kernel.waitForInitializationToComplete()

  return kernel
}
