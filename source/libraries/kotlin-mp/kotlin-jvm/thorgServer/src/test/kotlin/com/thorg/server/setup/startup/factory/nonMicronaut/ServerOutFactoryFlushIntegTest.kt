package com.thorg.server.setup.startup.factory.nonMicronaut

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.file.directory
import com.asgard.core.out.LogLevel
import com.asgard.core.out.impl.backup.logBackup.LogBackupFile
import com.asgard.core.out.impl.backup.logBackup.LogBackupStdErr
import com.asgard.core.out.sink.core.file.ExtraOutOptions
import com.asgard.core.platform.AppRuntime
import com.asgard.core.threading.scope.LoggingScope
import com.asgard.core.util.system
import com.asgard.testTools.awaitility.AsgardAwaitility
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.cancel
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime

/**
 * Integration test to verify that logs written via ServerOutFactory are flushed
 * quickly to disk.
 *
 * This test validates that the logging pipeline (OutFactory -> ChanelledSinkFactory
 * -> LogChannelBackProcessor -> RotatingLogFileJsonSink) writes log entries to
 * disk with minimal delay, making them available for reading shortly after writing.
 */
@AnchorPoint("anchor_point.uHhVTYuAbTpb1YDUDfOJn4Kc.E")
@OptIn(ExperimentalKotest::class)
class ServerOutFactoryFlushIntegTest :
  AsgardDescribeSpec({

    describe("ServerOutFactory log flushing").config(enabledIf = { isIntegTestEnabled() }) {

      it("SHOULD flush logs to disk quickly") {
        // GIVEN a temporary workspace and ServerOutFactory setup
        val tempDir = createTempDirectory("server-out-flush-test")
        val directoryWorkspace = DirectoryWorkspace.standard(directory(tempDir.toString()))

        val logBackupStdErr = LogBackupStdErr(system())
        val homeThorgDirectory = HomeThorgDirectory.forCurrentUserTestsOnDesktop()
        val logBackup = LogBackupFile(logBackupStdErr, homeThorgDirectory.notUnderScm.logs)
        val loggingScope = LoggingScope.create(dispatcherProvider(AppRuntime.JVM_NON_MOBILE), logBackup)

        try {
          val serverOutFactory =
            ServerOutFactory(
              loggingScope = loggingScope,
              directoryWorkspace = directoryWorkspace,
              extraOutOptions = ExtraOutOptions.NONE,
              homeThorgDirectory = homeThorgDirectory,
              logBackup = logBackup,
              configuredLogLevel = LogLevel.INFO,
            )

          val outFactory = serverOutFactory.getOutFactory()
          val out = outFactory.getOutForClass(ServerOutFactoryFlushIntegTest::class)

          // WHEN we log a message
          val testMessage = "test_flush_timing_message"
          out.info(testMessage)

          // THEN the log entry should appear in the log file quickly
          val logDir = directoryWorkspace.thorg.tmp.logs

          // Use polling with timeout to verify flush happens quickly
          val timeTaken =
            measureTime {
              AsgardAwaitility
                .wait()
                .atMost(200.milliseconds)
                .pollDelay(10.milliseconds)
                .until {
                  val logFiles = logDir.listFiles()
                  if (logFiles.isEmpty()) {
                    false
                  } else {
                    val logContents = logFiles.joinToString("\n") { it.readText() }
                    logContents.contains(testMessage)
                  }
                }
            }
          timeTaken.inWholeMilliseconds shouldBeLessThan 200
          println("log_flush_time: ${timeTaken.inWholeMilliseconds} ms")

          // Verify the log content is correct
          val logFiles = logDir.listFiles()
          logFiles.isNotEmpty() shouldBe true

          val logContents = logFiles.joinToString("\n") { it.readText() }
          logContents shouldContain testMessage
        } finally {
          // Cleanup resources
          loggingScope.cancel()
          tempDir.toFile().deleteRecursively()
        }
      }
    }
  })
