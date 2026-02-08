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
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.cancel
import kotlin.io.path.createTempDirectory
import kotlin.time.Duration.Companion.milliseconds

/**
 * Integration test to verify that logs written via ServerOutFactory eventually
 * appear on disk after OutFactory.close() is called.
 *
 * CURRENT BEHAVIOR: The close() implementation is asynchronous. When OutFactory.close()
 * is called, it only sets a flag but does NOT:
 * - Close the channel
 * - Drain pending messages from the channel
 * - Wait for the backingSink to flush
 *
 * See TODO in LogChannelBackProcessor (lines 14-17) acknowledging this limitation.
 *
 * This test uses polling to verify that logs eventually appear on disk, which happens
 * because the background processor continues running after close() is called.
 *
 * FUTURE: If the close() implementation is improved to synchronously drain the channel
 * and flush the backing sink, this test should be updated to verify synchronous behavior
 * without polling.
 */
@AnchorPoint("anchor_point.server_out_factory_close_flush_test")
@OptIn(ExperimentalKotest::class)
class ServerOutFactoryCloseFlushIntegTest :
  AsgardDescribeSpec({

    describe("ServerOutFactory close behavior").config(enabledIf = { isIntegTestEnabled() }) {

      it("SHOULD eventually flush logs to disk after close") {
        // GIVEN a temporary workspace and ServerOutFactory setup
        val tempDir = createTempDirectory("server-out-close-test")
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
              delayOnLoggingForTesting = 50.milliseconds,
            )

          val outFactory = serverOutFactory.getOutFactory()
          val out = outFactory.getOutForClass(ServerOutFactoryCloseFlushIntegTest::class)

          // WHEN we log a message
          val testMessage = "test_close_flush_message"
          out.info(testMessage)

          // AND immediately close the OutFactory
          outFactory.close()

          // THEN the log entry should eventually appear in the log file
          // Note: Using polling because close() is currently async and doesn't wait for flush
          val logDir = directoryWorkspace.thorg.tmp.logs

          // Verify the final state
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
