package com.thorg.server.setup.startup.factory.nonMicronaut

import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.file.directory
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.backup.logBackup.LogBackupFile
import com.asgard.core.out.impl.backup.logBackup.LogBackupStdErr
import com.asgard.core.out.sink.core.file.ExtraOutOptions
import com.asgard.core.platform.AppRuntime
import com.asgard.core.threading.collections.MutableSynchronizedList
import com.asgard.core.threading.scope.LoggingScope
import com.asgard.core.util.system
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveAtLeastSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.cancel
import kotlin.io.path.createTempDirectory

/**
 * Tests that [ServerOutFactory] properly includes passed-in [OutConsumer]s.
 *
 * This is important for the [com.thorg.core.out.ErrorLogEventOutConsumer] which
 * is passed to ServerOutFactory to receive error-level logs for event emission.
 */
@OptIn(ExperimentalKotest::class)
class ServerOutFactoryPassedInConsumersTest :
  AsgardDescribeSpec({

    describe("ServerOutFactory passedInOutConsumers").config(enabledIf = { isIntegTestEnabled() }) {

      it("WHEN OutConsumer passed to ServerOutFactory THEN it receives logged messages") {
        // GIVEN a custom OutConsumer that captures messages
        val capturedMessages = MutableSynchronizedList<OutDataLine>()
        val capturingConsumer =
          object : OutConsumer {
            override suspend fun consume(outDataLine: OutDataLine) {
              capturedMessages.add(outDataLine)
            }
          }

        val tempDir = createTempDirectory("server-out-consumer-test")
        val directoryWorkspace = DirectoryWorkspace.standard(directory(tempDir.toString()))

        val logBackupStdErr = LogBackupStdErr(system())
        val homeThorgDirectory = HomeThorgDirectory.forCurrentUserTestsOnDesktop()
        val logBackup = LogBackupFile(logBackupStdErr, homeThorgDirectory.notUnderScm.logs)
        val loggingScope = LoggingScope.create(dispatcherProvider(AppRuntime.JVM_NON_MOBILE), logBackup)

        try {
          // GIVEN ServerOutFactory with our consumer passed in
          val serverOutFactory =
            ServerOutFactory(
              loggingScope = loggingScope,
              directoryWorkspace = directoryWorkspace,
              extraOutOptions = ExtraOutOptions.NONE,
              homeThorgDirectory = homeThorgDirectory,
              logBackup = logBackup,
              configuredLogLevel = LogLevel.INFO,
              passedInOutConsumers = listOf(capturingConsumer),
            )

          val outFactory = serverOutFactory.getOutFactory()
          val out = outFactory.getOutForClass(ServerOutFactoryPassedInConsumersTest::class)

          // WHEN we log messages at different levels
          out.info("info_message")
          out.warn("warn_message")
          out.error("error_message")

          // THEN the passed-in consumer should have received the messages
          capturedMessages.toList().filter { it.message == "info_message" } shouldHaveAtLeastSize 1
          capturedMessages.toList().filter { it.message == "warn_message" } shouldHaveAtLeastSize 1
          capturedMessages.toList().filter { it.message == "error_message" } shouldHaveAtLeastSize 1
        } finally {
          loggingScope.cancel()
          tempDir.toFile().deleteRecursively()
        }
      }

      it("WHEN multiple OutConsumers passed THEN all receive logged messages") {
        // GIVEN two custom OutConsumers
        val capturedMessages1 = MutableSynchronizedList<OutDataLine>()
        val consumer1 =
          object : OutConsumer {
            override suspend fun consume(outDataLine: OutDataLine) {
              capturedMessages1.add(outDataLine)
            }
          }

        val capturedMessages2 = MutableSynchronizedList<OutDataLine>()
        val consumer2 =
          object : OutConsumer {
            override suspend fun consume(outDataLine: OutDataLine) {
              capturedMessages2.add(outDataLine)
            }
          }

        val tempDir = createTempDirectory("server-out-multi-consumer-test")
        val directoryWorkspace = DirectoryWorkspace.standard(directory(tempDir.toString()))

        val logBackupStdErr = LogBackupStdErr(system())
        val homeThorgDirectory = HomeThorgDirectory.forCurrentUserTestsOnDesktop()
        val logBackup = LogBackupFile(logBackupStdErr, homeThorgDirectory.notUnderScm.logs)
        val loggingScope = LoggingScope.create(dispatcherProvider(AppRuntime.JVM_NON_MOBILE), logBackup)

        try {
          // GIVEN ServerOutFactory with both consumers
          val serverOutFactory =
            ServerOutFactory(
              loggingScope = loggingScope,
              directoryWorkspace = directoryWorkspace,
              extraOutOptions = ExtraOutOptions.NONE,
              homeThorgDirectory = homeThorgDirectory,
              logBackup = logBackup,
              configuredLogLevel = LogLevel.INFO,
              passedInOutConsumers = listOf(consumer1, consumer2),
            )

          val outFactory = serverOutFactory.getOutFactory()
          val out = outFactory.getOutForClass(ServerOutFactoryPassedInConsumersTest::class)

          // WHEN we log a message
          out.info("test_multi_consumer_message")

          // THEN both consumers should receive the message
          capturedMessages1.toList().any { it.message == "test_multi_consumer_message" } shouldBe true
          capturedMessages2.toList().any { it.message == "test_multi_consumer_message" } shouldBe true
        } finally {
          loggingScope.cancel()
          tempDir.toFile().deleteRecursively()
        }
      }

      it("WHEN no OutConsumers passed THEN factory still works") {
        // GIVEN ServerOutFactory with no passed-in consumers (default)
        val tempDir = createTempDirectory("server-out-no-consumer-test")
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
              // passedInOutConsumers defaults to empty list
            )

          val outFactory = serverOutFactory.getOutFactory()
          val out = outFactory.getOutForClass(ServerOutFactoryPassedInConsumersTest::class)

          // WHEN/THEN logging should work without error
          out.info("test_no_consumer_message")
          // If we get here without exception, the test passes
        } finally {
          loggingScope.cancel()
          tempDir.toFile().deleteRecursively()
        }
      }
    }
  })
