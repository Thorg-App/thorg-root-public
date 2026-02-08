package com.thorg.server.setup.startup.factory.nonMicronaut

import com.asgard.AsgardEnvironment
import com.asgard.core.out.LogLevel
import com.asgard.core.out.LogLevelProviderImpl
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.OutGeneralFactory
import com.asgard.core.out.impl.backup.logBackup.LogBackupFile
import com.asgard.core.out.impl.console.impl.Color
import com.asgard.core.out.impl.console.impl.ConsoleOutputUtil
import com.asgard.core.out.impl.consumers.ConsoleConsumer
import com.asgard.core.out.impl.dev_only.RecentValueToFileLogger
import com.asgard.core.out.sink.chanelled.ChanelledSinkFactory
import com.asgard.core.out.sink.core.file.ExtraOutOptions
import com.asgard.core.out.sink.core.file.rotating.RotatingLogFileJsonSink
import com.asgard.core.out.sink.core.file.rotating.RotatingLogFilePathProviderImpl
import com.asgard.core.out.sink.decorator.BackupWrappedLogSink
import com.asgard.core.threading.scope.LoggingScope
import com.thorg.core.Constants
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.server.setup.util.EnvHelper.Companion.shouldLogLatestLogLinesSeparately
import com.thorg.server.setup.util.SetupLevelFilePathsFactory
import kotlin.time.Duration

/** Pre-Micronaut */
class ServerOutFactory(
  val loggingScope: LoggingScope,
  val directoryWorkspace: DirectoryWorkspace,
  val extraOutOptions: ExtraOutOptions,
  val homeThorgDirectory: HomeThorgDirectory,
  val logBackup: LogBackupFile,
  val configuredLogLevel: LogLevel,
  val passedInOutConsumers: List<OutConsumer> = listOf(),
  val delayOnLoggingForTesting: Duration = Duration.ZERO,
) {
  suspend fun getOutFactory(): OutFactory {
    val fileFactory = SetupLevelFilePathsFactory(directoryWorkspace)

    val logLevelProvider = getLogLevelProvider()

    if (AsgardEnvironment.buildType.isNonRelease) {
      consolePrintLocationOfOutFile(fileFactory, directoryWorkspace)
    }

    val backingLogSink =
      BackupWrappedLogSink(
        backingSink =
          RotatingLogFileJsonSink(
            RotatingLogFilePathProviderImpl(
              directoryWorkspace.thorg.tmp.logs,
              filePrefix = "server_logs",
            ),
            delayOnLoggingForTesting,
          ),
        backupSink =
          RotatingLogFileJsonSink(
            RotatingLogFilePathProviderImpl(
              homeThorgDirectory.notUnderScm.logs,
              filePrefix = "server_logs",
            ),
            delayOnLoggingForTesting,
          ),
        finalLogBackup = logBackup,
      )

    val sink =
      ChanelledSinkFactory(
        loggingScope,
        Constants.Timeout.Shutdown.LOGGING_FLUSH,
      ).getSink(backingLogSink)

    val outFactory =
      OutGeneralFactory(
        sink,
        logLevelProvider,
        getOutConsumers(fileFactory),
        loggingScope.logBackup,
      )

    return outFactory
  }

  private fun getLogLevelProvider(): LogLevelProviderImpl = LogLevelProviderImpl(configuredLogLevel)

  private fun getOutConsumers(fileFactory: SetupLevelFilePathsFactory): MutableList<OutConsumer> {
    val outConsumers = mutableListOf<OutConsumer>()
    outConsumers.addAll(this.passedInOutConsumers)

    if (AsgardEnvironment.buildType.isNonRelease) {
      if (shouldLogLatestLogLinesSeparately()) {
        outConsumers.add(RecentValueToFileLogger(fileFactory.getLatestOutDirForDevelopment()))
      }
    }

    if (extraOutOptions != ExtraOutOptions.NONE) {
      // If the extra out options are none we can skip the out consumer addition.
      outConsumers.add(
        ConsoleConsumer(extraOutOptions),
      )
    }

    return outConsumers
  }

  private fun consolePrintLocationOfOutFile(
    fileFactory: SetupLevelFilePathsFactory,
    directoryWorkspace: DirectoryWorkspace,
  ) {
    ConsoleOutputUtil.println("")
    ConsoleOutputUtil.println("Workspace directory: [$directoryWorkspace]")
    ConsoleOutputUtil.print("Out is configured to write to directory=")
    val logDir = directoryWorkspace.thorg.tmp.logs.absoluteNormalizedPathStr
    ConsoleOutputUtil.println(logDir, color = Color.GREEN)
    ConsoleOutputUtil.print("Suggested usage: ")
    ConsoleOutputUtil.println("tail -F $logDir/*.jsonl | jq_unbuffered -c", color = Color.GREEN)
    ConsoleOutputUtil.println("")

    if (shouldLogLatestLogLinesSeparately()) {
      ConsoleOutputUtil.print("Latest log lines are being logged separately to ")
      ConsoleOutputUtil.println(fileFactory.getLatestOutDirForDevelopment().absoluteNormalizedPathStr, color = Color.GREEN)
      ConsoleOutputUtil.println("")
    }
  }
}
