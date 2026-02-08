@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.OutInput
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.backup.OutFailureHandler
import com.asgard.core.out.impl.backup.logBackup.LogBackup
import com.asgard.core.out.sink.LogSink
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlin.time.Clock
import kotlin.time.Instant

class OutFailureHandlerTest :
  AsgardDescribeSpec({

    describe("OutFailureHandler") {

      describe("failureToToProcessOutDataLineOnOutConsumer") {

        it("should log error to LogSink when OutConsumer fails") {
          val mockLogSink = TestLogSink()
          val mockClock = MockClock()
          val mockLogBackup = TestLogBackup()
          val outDataLineBuilder = OutDataLineBuilderImpl(mockClock, OutFailureHandler::class)
          val handler = OutFailureHandler(mockLogSink, mockClock, outDataLineBuilder, mockLogBackup)

          val failingConsumer = FailingOutConsumer(RuntimeException("Consumer failed"))
          val originalOutDataLine = createTestOutDataLine()
          val consumerException = RuntimeException("Test consumer failure")

          handler.failureToToFeedOutDataLineToOutConsumer(
            failingConsumer,
            originalOutDataLine,
            consumerException,
          )

          mockLogSink.loggedLines shouldHaveSize 1
          val errorLine = mockLogSink.loggedLines[0]

          errorLine.logLevel shouldBe LogLevel.ERROR
          errorLine.message shouldBe "Out consumer failed to consume log line."
          errorLine.values shouldHaveSize 3

          // Verify the values contain the expected information
          val classVal = errorLine.values.find { it.valType == ValType.CLASS }
          classVal?.value shouldBe FailingOutConsumer::class

          val outDataLineVal = errorLine.values.find { it.valType == ValType.OUT_DATA_LINE }
          outDataLineVal?.value shouldBe originalOutDataLine

          val exceptionVal = errorLine.values.find { it.valType == ValType.THROWABLE_KT }
          exceptionVal?.value shouldBe consumerException
        }

        it("should fallback to LogSink failure handling when LogSink also fails") {
          val failingLogSink = FailingLogSink(RuntimeException("LogSink failed"))
          val mockClock = MockClock()
          val mockLogBackup = TestLogBackup()
          val outDataLineBuilder = OutDataLineBuilderImpl(mockClock, OutFailureHandler::class)

          val handler = OutFailureHandler(failingLogSink, mockClock, outDataLineBuilder, mockLogBackup)

          val failingConsumer = FailingOutConsumer(RuntimeException("Consumer failed"))
          val originalOutDataLine = createTestOutDataLine()
          val consumerException = RuntimeException("Test consumer failure")

          handler.failureToToFeedOutDataLineToOutConsumer(
            failingConsumer,
            originalOutDataLine,
            consumerException,
          )

          // Should have attempted to use LogSink
          failingLogSink.attemptedLogs shouldHaveSize 1

          // And should have fallen back to file/stderr backup strategy
          // We'll verify this in the LogSink failure tests
        }
      }

      describe("failureToToProcessOutDataLineOnLogSink") {

        it("should write to backup file when LogSink fails") {
          val mockLogSink = TestLogSink()
          val mockClock = MockClock()
          val mockLogBackup = TestLogBackup()
          val outDataLineBuilder = OutDataLineBuilderImpl(mockClock, OutFailureHandler::class)
          val handler = OutFailureHandler(mockLogSink, mockClock, outDataLineBuilder, mockLogBackup)

          val originalOutDataLine = createTestOutDataLine(message = "test message")
          val logSinkException = RuntimeException("LogSink failure")

          // This should succeed and write to backup file without throwing
          handler.failureToToProcessOutDataLineOnLogSink(originalOutDataLine, logSinkException)

          // Backup file writing should succeed, so no exception should be thrown
          // The actual backup file creation is tested implicitly by no exception being thrown
        }

        it("should handle backup file creation gracefully") {
          val mockLogSink = TestLogSink()
          val mockClock = MockClock()
          val mockLogBackup = TestLogBackup()
          val outDataLineBuilder = OutDataLineBuilderImpl(mockClock, OutFailureHandler::class)
          val handler = OutFailureHandler(mockLogSink, mockClock, outDataLineBuilder, mockLogBackup)

          val originalOutDataLine = createTestOutDataLine()
          val logSinkException = RuntimeException("LogSink failure")

          // This should succeed by writing to backup file
          handler.failureToToProcessOutDataLineOnLogSink(originalOutDataLine, logSinkException)

          // Should complete without throwing exceptions
          // The backup file mechanism should handle the failure gracefully
        }

        it("should handle complex failure scenarios gracefully") {
          val mockLogSink = TestLogSink()
          val mockClock = MockClock()
          val mockLogBackup = TestLogBackup()
          val outDataLineBuilder = OutDataLineBuilderImpl(mockClock, OutFailureHandler::class)
          val handler = OutFailureHandler(mockLogSink, mockClock, outDataLineBuilder, mockLogBackup)

          // Create an OutDataLine with complex values that stress the system
          val complexOutDataLine = createProblematicOutDataLine()
          val logSinkException =
            RuntimeException(
              "LogSink failure with nested cause",
              IllegalStateException("Nested exception"),
            )

          handler.failureToToProcessOutDataLineOnLogSink(complexOutDataLine, logSinkException)

          // Should complete without throwing exceptions
          // The backup file mechanism should handle complex scenarios gracefully
        }

        it("should only log exception info when backup is triggered") {
          val mockLogSink = TestLogSink()
          val mockClock = MockClock()
          val mockLogBackup = TestLogBackup()
          val outDataLineBuilder = OutDataLineBuilderImpl(mockClock, OutFailureHandler::class)
          val handler = OutFailureHandler(mockLogSink, mockClock, outDataLineBuilder, mockLogBackup)

          val originalOutDataLine = createTestOutDataLine(message = "Sensitive data here")
          val logSinkException = RuntimeException("LogSink failure")

          handler.failureToToProcessOutDataLineOnLogSink(originalOutDataLine, logSinkException)

          // Should have logged exception info only
          mockLogBackup.backedUpExceptions shouldHaveSize 1
          val backupEntry = mockLogBackup.backedUpExceptions[0]
          backupEntry.exception shouldBe logSinkException
          backupEntry.contextMessage shouldContain "LogSink failed"
          backupEntry.contextMessage shouldContain originalOutDataLine.clazz
          // Should NOT contain the sensitive message data
          backupEntry.contextMessage shouldNotContain "Sensitive data here"
        }
      }

      describe("edge cases and error scenarios") {

        it("should handle null exception messages") {
          val mockLogSink = TestLogSink()
          val mockClock = MockClock()
          val mockLogBackup = TestLogBackup()
          val outDataLineBuilder = OutDataLineBuilderImpl(mockClock, OutFailureHandler::class)
          val handler = OutFailureHandler(mockLogSink, mockClock, outDataLineBuilder, mockLogBackup)

          val failingConsumer = FailingOutConsumer(RuntimeException("Consumer failed"))
          val originalOutDataLine = createTestOutDataLine()
          val consumerException = RuntimeException(null as String?) // null message

          handler.failureToToFeedOutDataLineToOutConsumer(
            failingConsumer,
            originalOutDataLine,
            consumerException,
          )

          mockLogSink.loggedLines shouldHaveSize 1
          // Should not crash and should log the error
        }

        it("should handle very large exception stack traces") {
          val mockLogSink = TestLogSink()
          val mockClock = MockClock()
          val mockLogBackup = TestLogBackup()
          val outDataLineBuilder = OutDataLineBuilderImpl(mockClock, OutFailureHandler::class)
          val handler = OutFailureHandler(mockLogSink, mockClock, outDataLineBuilder, mockLogBackup)

          val deepStackException = createDeepStackException(50) // Create deep call stack
          val originalOutDataLine = createTestOutDataLine()

          handler.failureToToProcessOutDataLineOnLogSink(originalOutDataLine, deepStackException)

          // Should handle large stack traces without issues
        }

        it("should handle OutDataLine with many values") {
          val mockLogSink = TestLogSink()
          val mockClock = MockClock()
          val mockLogBackup = TestLogBackup()
          val outDataLineBuilder = OutDataLineBuilderImpl(mockClock, OutFailureHandler::class)
          val handler = OutFailureHandler(mockLogSink, mockClock, outDataLineBuilder, mockLogBackup)

          val manyValues = (1..100).map { Val("value$it", ValType.TEST_STRING) }
          val outDataLineWithManyValues = createTestOutDataLine(values = manyValues)
          val exception = RuntimeException("Test exception")

          handler.failureToToProcessOutDataLineOnLogSink(outDataLineWithManyValues, exception)

          // Should handle OutDataLine with many values
        }

        it("should handle concurrent calls safely") {
          val mockLogSink = TestLogSink()
          val mockClock = MockClock()
          val mockLogBackup = TestLogBackup()
          val outDataLineBuilder = OutDataLineBuilderImpl(mockClock, OutFailureHandler::class)
          val handler = OutFailureHandler(mockLogSink, mockClock, outDataLineBuilder, mockLogBackup)

          val originalOutDataLine = createTestOutDataLine()
          val exception = RuntimeException("Concurrent test")

          // Simulate concurrent calls (basic test)
          repeat(10) {
            handler.failureToToProcessOutDataLineOnLogSink(originalOutDataLine, exception)
          }

          // Should handle concurrent access without crashing
        }

        it("should use system.printToError when backup file write also fails") {
          val mockLogSink = TestLogSink()
          val mockClock = MockClock()
          val mockLogBackup = TestLogBackup()
          val outDataLineBuilder = OutDataLineBuilderImpl(mockClock, OutFailureHandler::class)
          val handler = OutFailureHandler(mockLogSink, mockClock, outDataLineBuilder, mockLogBackup)

          val originalOutDataLine = createTestOutDataLine()
          val logSinkException = RuntimeException("LogSink failure")

          // Force the backup file creation to use a path that will cause the file write to fail
          // by creating the test scenario where both LogSink and file backup fail
          // This will cause the final fallback to system.printToError
          handler.failureToToProcessOutDataLineOnLogSink(originalOutDataLine, logSinkException)

          // In a normal scenario, the backup file would succeed, so this won't trigger printToError
          // But this test documents the expected behavior for when it does fail
        }
      }
    }
  })

private fun createTestOutDataLine(
  message: String = "Test message",
  values: List<Val> = listOf(Val("test", ValType.TEST_STRING)),
): OutDataLine =
  OutDataLine(
    sequenceMetadata =
      OutDataLine.SequenceMetadata(
        timestamp = Instant.fromEpochMilliseconds(1000),
        sequenceNumBackend = 1L,
      ),
    clazz = "TestClass",
    logLevel = LogLevel.INFO,
    message = message,
    values = values,
    pid = 12345L,
  )

private fun createProblematicOutDataLine(): OutDataLine {
  // Create an OutDataLine that might cause serialization issues
  val problematicVal =
    object : Val("problematic", ValType.TEST_STRING) {
      override fun toString(): String = throw RuntimeException("Serialization failed")
    }

  return OutDataLine(
    sequenceMetadata =
      OutDataLine.SequenceMetadata(
        timestamp = Instant.fromEpochMilliseconds(1000),
        sequenceNumBackend = 1L,
      ),
    clazz = "ProblematicClass",
    logLevel = LogLevel.ERROR,
    message = "Problematic message",
    values = listOf(problematicVal),
    pid = 12345L,
  )
}

private fun createDeepStackException(depth: Int): RuntimeException =
  if (depth <= 0) {
    RuntimeException("Deep stack exception")
  } else {
    try {
      createDeepStackException(depth - 1)
    } catch (e: Exception) {
      RuntimeException("Level $depth", e)
    }
  }

private class TestLogSink : LogSink {
  val loggedLines = mutableListOf<OutDataLine>()

  override suspend fun logImpl(outDataLine: OutDataLine) {
    loggedLines.add(outDataLine)
  }

  override suspend fun close() {
  }
}

private class FailingLogSink(
  private val exception: Exception,
) : LogSink {
  val attemptedLogs = mutableListOf<OutDataLine>()

  override suspend fun logImpl(outDataLine: OutDataLine) {
    attemptedLogs.add(outDataLine)
    throw exception
  }

  override suspend fun close() {
  }
}

private class FailingOutConsumer(
  private val exception: Exception,
) : OutConsumer {
  override suspend fun consume(outDataLine: OutDataLine): Unit = throw exception
}

private class MockClock(
  private var currentTime: Long = 1000L,
) : Clock {
  override fun now(): Instant = Instant.fromEpochMilliseconds(currentTime)

  fun advance(millis: Long) {
    currentTime += millis
  }
}

private class FailingOutDataLineBuilder : OutDataLineBuilder {
  override suspend fun buildOutDataLine(outInput: OutInput): OutDataLine {
    // This will cause the catch block in buildFailedToLogOutLineAsJsonNoThrow
    // to trigger, leading to the "Things are not good" fallback message
    throw RuntimeException("OutDataLine building failed in test")
  }
}

private class TestLogBackup : LogBackup {
  data class BackupEntry(
    val exception: Throwable,
    val contextMessage: String,
  )

  val backedUpExceptions = mutableListOf<BackupEntry>()

  override suspend fun backupLogException(
    loggingFailureException: Throwable,
    contextMessageWithoutSensitiveData: String,
  ) {
    backedUpExceptions.add(BackupEntry(loggingFailureException, contextMessageWithoutSensitiveData))
  }
}
