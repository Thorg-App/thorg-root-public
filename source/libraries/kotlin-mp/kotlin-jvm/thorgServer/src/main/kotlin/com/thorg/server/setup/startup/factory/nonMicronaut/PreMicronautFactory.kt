package com.thorg.server.setup.startup.factory.nonMicronaut

import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.extensions.toMWV
import com.asgard.core.file.lock.PidWritingProcessFileLock
import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.lifecycle.impl.CloseUtil
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.backup.logBackup.LogBackupFile
import com.asgard.core.out.impl.backup.logBackup.LogBackupStdErr
import com.asgard.core.platform.AppRuntime
import com.asgard.core.threading.coordination.CountDownLatch
import com.asgard.core.threading.extensions.namedChildScope
import com.asgard.core.threading.scope.LoggingScope
import com.asgard.core.threading.scope.TopCoroutineScope
import com.asgard.core.util.getStackTraceAsString
import com.asgard.core.util.system
import com.asgard.core.util.time.MainStartTimeMark
import com.asgardjvm.core.process.OSProcessChecker
import com.thorg.core.data.config.backendConfig.ThorgBackendConfig
import com.thorg.core.data.core.MachineName
import com.thorg.core.data.core.ThorgUsername
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.core.data.environment.directories.file.PortFile
import com.thorg.core.data.environment.directories.server.serverDir
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.SingleProcessPerWorkspaceVerifier
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.impl.PidFileLockingVerifier
import com.thorg.core.orchestration.config.ThorgConfigManager
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.impl.EventSystemImpl
import com.thorg.core.out.ErrorLogEventOutConsumer
import com.thorg.server.setup.shutdown.ShutdownCleanupListener
import com.thorg.server.setup.startup.portMarking.PortMarker
import com.thorg.server.setup.startup.startupChecker.NoOpStartupEligibilityChecker
import com.thorg.server.setup.startup.startupChecker.StartupEligibilityChecker
import com.thorg.server.setup.util.StartupEnvVariableUtil
import io.netty.util.concurrent.GlobalEventExecutor
import java.util.concurrent.TimeUnit

/**
 *  Factory that is used during startup prior to getting into micronaut factories.
 *
 *  We do this to be able to perform our checks of whether we can safely start
 *  before allowing micronaut to attempt to start its port listening.*/
interface PreMicronautFactory {
  suspend fun getStartupData(
    args: Array<String>,
    mainStartTimeMark: MainStartTimeMark,
  ): PreMicronautStartupData

  companion object {
    fun standard(): PreMicronautFactory = PreMicronautFactoryImpl()
  }
}

/**
 * ### Regarding closing
 * This object contains data that is [com.asgard.core.lifecycle.AsgardCloseable] however, we
 * do not make this entire object closeable, due to difference in time when we can close
 * different fields of this object.
 *
 * For example, we can close [portMarker] (delete port file), right at beginning of
 * server shutdown. However, we cannot close [outFactory] until one of the last
 * steps that we do as others could very well be writing logs during their close operations.
 *
 * Similarly, [eventSystem] must be closed before [outFactory] since it uses OutFactory
 * for logging during its close operation. See [ShutdownCleanupListener] for the closing sequence.
 * */
data class PreMicronautStartupData(
  val mainStartTimeMark: MainStartTimeMark,
  val directoryWorkspace: DirectoryWorkspace,
  val thorgUsername: ThorgUsername,
  val machineName: MachineName,
  val outFactory: OutFactory,
  val startupEligibilityChecker: StartupEligibilityChecker,
  val portMarker: PortMarker,
  val thorgConfigManager: ThorgConfigManager,
  val osProcessChecker: OSProcessChecker,
  val shutdownLatch: CountDownLatch,
  val thorgBackendConfig: ThorgBackendConfig,
  val appRuntime: AppRuntime,
  val homeThorgDirectory: HomeThorgDirectory,
  val dispatcherProvider: DispatcherProvider,
  val topCoroutineScope: TopCoroutineScope,
  val eventSystem: EventSystem,
  val singleProcessPerWorkspaceVerifier: SingleProcessPerWorkspaceVerifier,
) : AsgardCloseable {
  @Volatile
  private var isClosing = false

  override suspend fun close() {
    if (isClosing) {
      // Someone is already closing this no need to call it again.
      return
    }
    isClosing = true

    val out = outFactory.getOutForClass(PreMicronautStartupData::class)
    val closeUtil = CloseUtil(outFactory, ShutdownCleanupListener::class)

    // Close EventSystem before OutFactory since EventSystem uses OutFactory for logging
    // Note: EventSystem is no longer closed by ThorgKernel since it's now owned at the
    // PreMicronautStartupData level
    closeUtil.closeIfErrorLogDontThrow(this.eventSystem)

    closeUtil.closeIfErrorLogDontThrow(this.startupEligibilityChecker)
    closeUtil.closeIfErrorLogDontThrow(this.portMarker)

    try {
      GlobalEventExecutor.INSTANCE
        .shutdownGracefully(0, 100, TimeUnit.MILLISECONDS)
        .awaitUninterruptibly()
    } catch (e: Exception) {
      out.warn(e.toMWV("GlobalEventExecutor_threw_onShutdown"))
    }

    closeUtil.closeIfErrorLogDontThrow(this.singleProcessPerWorkspaceVerifier)
    out.infoHighlight("PreMicronautStartupData - about to close out factory")

    // Let's close down out factory as we are close to exiting the process.
    // This should trigger any clean up in the output sinks (like flushing log files).
    //
    // We cannot use close util as it relies on Out. And we are closing out factory here.
    try {
      this.outFactory.close()
    } catch (e: Exception) {
      println("ERROR failed to close outFactory. Exception: " + getStackTraceAsString(e))
    }

    // Signal the main thread that shutdown is complete, and we can exit the process.
    this.shutdownLatch.countDown()
  }
}

private class PreMicronautFactoryImpl : PreMicronautFactory {
  override suspend fun getStartupData(
    args: Array<String>,
    mainStartTimeMark: MainStartTimeMark,
  ): PreMicronautStartupData {
    val thorgBackendConfig: ThorgBackendConfig = ArgsParser.parse(args)

    val appRuntime = AppRuntime.JVM_NON_MOBILE
    val dispatcherProvider = dispatcherProvider(appRuntime)

    // We will call .ensureGitIgnoreConfigured on this as soon as we have an outFactory
    val homeThorgDirectory = HomeThorgDirectory.forCurrentUserOnDesktop()

    val logBackupFile =
      LogBackupFile(
        LogBackupStdErr(system()),
        logParentDir = homeThorgDirectory.notUnderScm.logs,
      )

    val loggingScope = LoggingScope.create(dispatcherProvider, logBackupFile)
    val directoryWorkspace =
      DirectoryWorkspace.standard(
        com.asgard.core.file.impl
          .filePath(thorgBackendConfig.startup.workspacePath),
      )

    val errorLogEventOutConsumer = ErrorLogEventOutConsumer()

    val outFactory =
      ServerOutFactory(
        loggingScope,
        directoryWorkspace,
        thorgBackendConfig.devOptions.extraOutOptions,
        homeThorgDirectory,
        logBackupFile,
        passedInOutConsumers = listOf(errorLogEventOutConsumer),
        configuredLogLevel = thorgBackendConfig.advancedConfig.logLevel,
      ).getOutFactory()

    // Configure gitignore for the home Thorg directory to prevent accidental commits
    homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)

    StartupEnvVariableUtil.logEnvironmentVariablesOfInterest(outFactory)

    // Create TopCoroutineScope for use by EventSystem and other early components
    val topCoroutineScope = TopCoroutineScope.default(dispatcherProvider, outFactory)

    // Create EventSystem early so it can be used by OutConsumer and other early components
    val eventSystem =
      EventSystemImpl(
        outFactory,
        topCoroutineScope.namedChildScope("EventSystem"),
      )

    // Hook ErrorLogEventOutConsumer to EventSystem for error event emission
    errorLogEventOutConsumer.hookEventSystem(eventSystem)

    val instanceDir = directoryWorkspace.thorg.tmp.serverDir.instanceDir

    // We are currently looking checking if the server is already running as and connect
    // to it from VSC code [ThorgServerLifecycleManager](thorg://notes/kmixws8msb6872tuqlbmgoc)
    // as that's our only client for now, simplifying the startup process to avoid
    // startup check of processes.
    val startupEligibilityChecker = NoOpStartupEligibilityChecker()

    return PreMicronautStartupData(
      mainStartTimeMark,
      directoryWorkspace,
      ThorgUsername(thorgBackendConfig.startup.thorgUsername),
      MachineName(thorgBackendConfig.startup.machineName),
      outFactory,
      startupEligibilityChecker,
      PortMarker(
        PortFile(instanceDir, outFactory),
        outFactory,
      ),
      ThorgConfigManager.standard(directoryWorkspace.thorg.dataDir),
      OSProcessChecker.standard(),
      CountDownLatch(1),
      thorgBackendConfig = thorgBackendConfig,
      appRuntime = appRuntime,
      homeThorgDirectory = homeThorgDirectory,
      dispatcherProvider = dispatcherProvider,
      topCoroutineScope = topCoroutineScope,
      eventSystem = eventSystem,
      singleProcessPerWorkspaceVerifier =
        PidFileLockingVerifier(
          PidWritingProcessFileLock(
            outFactory,
            instanceDir.pidFile.file.path,
          ),
        ),
    )
  }
}
