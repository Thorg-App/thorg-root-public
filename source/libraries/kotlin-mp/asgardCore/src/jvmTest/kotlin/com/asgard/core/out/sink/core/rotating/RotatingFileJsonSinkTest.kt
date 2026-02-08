@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.sink.core.rotating

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.LogLevel
import com.asgard.core.out.ThreadInfo
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.sink.core.file.rotating.RotatingLogFileJsonSink
import com.asgard.core.out.sink.core.file.rotating.RotatingLogFilePathProviderImpl
import com.asgard.core.util.env
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.*
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

// Helper function to create temporary test directories
private fun tmpTestDirectory(namePrefix: String = "rotating_test"): Directory {
  val baseDir =
    filePath(
      env("THORG_ROOT"),
      ".out",
      "tmp",
      "${namePrefix}_${System.currentTimeMillis()}",
    )
  return directory(baseDir.absoluteNormalizedPathStr).mkdirs()
}

class RotatingFileJsonSinkTest :
  AsgardDescribeSpec({

    describe("RotatingFileJsonSink") {

      describe("file naming") {
        it("creates file with correct date-based name") {
          // GIVEN: a specific date
          val testDir = tmpTestDirectory("date_naming")
          val pathProvider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "test_logs",
            )
          val sink = RotatingLogFileJsonSink(pathProvider)

          // Create a log line for a specific date
          val timestamp = Instant.parse("2025-01-15T10:30:00Z")
          val logLine = createTestLogLine(timestamp)

          // WHEN: logging a line
          runBlocking {
            sink.logImpl(logLine)
          }

          // THEN: file should be created with correct name
          val expectedFileName = "test_logs.2025_01_15.log"
          val logFile = testDir.resolve(expectedFileName)
          logFile.exists() shouldBe true

          // Cleanup
          runBlocking {
            sink.close()
          }
          testDir.deleteRecursively()
        }

        it("uses custom file prefix") {
          // GIVEN: custom prefix
          val testDir = tmpTestDirectory()
          val pathProvider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "my_app_logs",
            )
          val sink = RotatingLogFileJsonSink(pathProvider)

          val timestamp = Instant.parse("2025-03-20T15:45:00Z")
          val logLine = createTestLogLine(timestamp)

          // WHEN: logging with custom prefix
          runBlocking {
            sink.logImpl(logLine)
          }

          // THEN: file should use custom prefix
          val expectedFileName = "my_app_logs.2025_03_20.log"
          val logFile = testDir.resolve(expectedFileName)
          logFile.exists() shouldBe true

          // Cleanup
          runBlocking {
            sink.close()
          }
          testDir.deleteRecursively()
        }
      }

      describe("date-based rotation") {
        it("rotates to new file when date changes") {
          // GIVEN: logs spanning multiple days
          val testDir = tmpTestDirectory()
          val pathProvider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "rotating",
            )
          val sink = RotatingLogFileJsonSink(pathProvider)

          // Create logs for different days
          val day1Timestamp = Instant.parse("2025-01-10T23:59:00Z")
          val day2Timestamp = Instant.parse("2025-01-11T00:01:00Z")
          val day3Timestamp = Instant.parse("2025-01-12T12:00:00Z")

          val day1Log = createTestLogLine(day1Timestamp, "Day 1 log")
          val day2Log = createTestLogLine(day2Timestamp, "Day 2 log")
          val day3Log = createTestLogLine(day3Timestamp, "Day 3 log")

          // WHEN: logging across multiple days
          runBlocking {
            sink.logImpl(day1Log)
            sink.logImpl(day2Log)
            sink.logImpl(day3Log)
          }

          // THEN: separate files should be created for each day
          val file1 = testDir.resolve("rotating.2025_01_10.log")
          val file2 = testDir.resolve("rotating.2025_01_11.log")
          val file3 = testDir.resolve("rotating.2025_01_12.log")

          file1.exists() shouldBe true
          file2.exists() shouldBe true
          file3.exists() shouldBe true

          // Verify content is in correct files
          file1.readText() shouldContain "Day 1 log"
          file2.readText() shouldContain "Day 2 log"
          file3.readText() shouldContain "Day 3 log"

          // Cleanup
          runBlocking {
            sink.close()
          }
          testDir.deleteRecursively()
        }

        it("handles multiple logs for same date in single file") {
          // GIVEN: multiple logs for the same day
          val testDir = tmpTestDirectory()
          val pathProvider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "same_day",
            )
          val sink = RotatingLogFileJsonSink(pathProvider)

          val baseTimestamp = Instant.parse("2025-02-20T10:00:00Z")

          // Create multiple logs throughout the same day
          val morning = createTestLogLine(baseTimestamp, "Morning log")
          val afternoon = createTestLogLine(baseTimestamp + 6.hours, "Afternoon log")
          val evening = createTestLogLine(baseTimestamp + 10.hours, "Evening log")

          // WHEN: logging multiple times on same day
          runBlocking {
            sink.logImpl(morning)
            sink.logImpl(afternoon)
            sink.logImpl(evening)
          }

          // THEN: all logs should be in the same file
          val logFile = testDir.resolve("same_day.2025_02_20.log")
          logFile.exists() shouldBe true

          val content = logFile.readText()
          content shouldContain "Morning log"
          content shouldContain "Afternoon log"
          content shouldContain "Evening log"

          // Verify we have exactly 3 lines
          content.trim().split("\n").size shouldBe 3

          // Cleanup
          runBlocking {
            sink.close()
          }
          testDir.deleteRecursively()
        }
      }

      describe("timezone handling") {
        it("uses UTC timezone for date determination") {
          // GIVEN: a sink with path provider
          val testDir = tmpTestDirectory("utc_verification")
          val pathProvider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "logs",
            )
          val sink = RotatingLogFileJsonSink(pathProvider)

          // This timestamp is 2025-01-15 23:00 UTC
          // In Asia/Tokyo (UTC+9) this would be January 16
          // But we always use UTC, so file should be dated January 15
          val timestamp = Instant.parse("2025-01-15T23:00:00Z")
          val logLine = createTestLogLine(timestamp)

          // WHEN: logging with this timestamp
          runBlocking {
            sink.logImpl(logLine)
          }

          // THEN: file should use UTC date (January 15, not 16)
          testDir.resolve("logs.2025_01_15.log").exists() shouldBe true
          testDir.resolve("logs.2025_01_16.log").exists() shouldBe false

          // Cleanup
          runBlocking {
            sink.close()
          }
          testDir.deleteRecursively()
        }
      }

      describe("batch logging") {
        it("handles batch of logs spanning multiple dates") {
          // GIVEN: batch of logs across different days
          val testDir = tmpTestDirectory()
          val pathProvider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "batch",
            )
          val sink = RotatingLogFileJsonSink(pathProvider)

          val baseTimestamp = Instant.parse("2025-03-01T12:00:00Z")

          val logs =
            listOf(
              createTestLogLine(baseTimestamp, "Day 1 - Log 1"),
              createTestLogLine(baseTimestamp, "Day 1 - Log 2"),
              createTestLogLine(baseTimestamp + 1.days, "Day 2 - Log 1"),
              createTestLogLine(baseTimestamp + 1.days, "Day 2 - Log 2"),
              createTestLogLine(baseTimestamp + 2.days, "Day 3 - Log 1"),
            )

          // WHEN: batch logging
          runBlocking {
            sink.logImpl(logs)
          }

          // THEN: logs should be written to appropriate files based on their dates
          val file1 = testDir.resolve("batch.2025_03_01.log")
          val file2 = testDir.resolve("batch.2025_03_02.log")
          val file3 = testDir.resolve("batch.2025_03_03.log")

          file1.exists() shouldBe true
          file2.exists() shouldBe true
          file3.exists() shouldBe true

          // Verify correct distribution
          file1
            .readText()
            .trim()
            .split("\n")
            .size shouldBe 2 // 2 logs for day 1
          file2
            .readText()
            .trim()
            .split("\n")
            .size shouldBe 2 // 2 logs for day 2
          file3
            .readText()
            .trim()
            .split("\n")
            .size shouldBe 1 // 1 log for day 3

          // Cleanup
          runBlocking {
            sink.close()
          }
          testDir.deleteRecursively()
        }
      }

      describe("state management") {
        it("tracks current file and date correctly") {
          // GIVEN: a sink instance
          val testDir = tmpTestDirectory()
          val pathProvider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "state",
            )
          val sink = RotatingLogFileJsonSink(pathProvider)

          // Initially no current file
          runBlocking {
            pathProvider.getCurrentFile() shouldBe null
            pathProvider.getCurrentFileDate() shouldBe null
          }

          // WHEN: logging a line
          val timestamp = Instant.parse("2025-04-10T15:30:00Z")
          val logLine = createTestLogLine(timestamp)
          runBlocking {
            sink.logImpl(logLine)
          }

          // THEN: current file and date should be set
          runBlocking {
            pathProvider.getCurrentFile() shouldNotBe null
            pathProvider.getCurrentFileDate() shouldBe LocalDate(2025, 4, 10)
          }

          // WHEN: logging for a different date
          val nextDayTimestamp = timestamp + 1.days
          val nextDayLog = createTestLogLine(nextDayTimestamp)
          runBlocking {
            sink.logImpl(nextDayLog)
          }

          // THEN: current file and date should be updated
          runBlocking {
            pathProvider.getCurrentFileDate() shouldBe LocalDate(2025, 4, 11)
          }

          // WHEN: closing the sink
          runBlocking {
            sink.close()
          }

          // THEN: state should be cleared
          runBlocking {
            pathProvider.getCurrentFile() shouldBe null
            pathProvider.getCurrentFileDate() shouldBe null
          }

          // Cleanup
          testDir.deleteRecursively()
        }
      }

      describe("directory creation") {
        it("creates log directory if it doesn't exist") {
          // GIVEN: non-existent directory path
          val testDir = tmpTestDirectory("dir_creation").resolveDirectory("non/existent/path")
          testDir.exists() shouldBe false

          // WHEN: creating sink and logging
          val pathProvider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "logs",
            )
          val sink = RotatingLogFileJsonSink(pathProvider)

          val timestamp = Instant.parse("2025-01-15T10:00:00Z")
          val logLine = createTestLogLine(timestamp)

          runBlocking {
            sink.logImpl(logLine)
          }

          // THEN: directory should be created
          testDir.exists() shouldBe true

          // Cleanup
          runBlocking {
            sink.close()
          }
          testDir.deleteRecursively()
        }
      }

      describe("dependency injection") {
        it("accepts RotatingFilePathProvider instance via constructor") {
          // GIVEN: a custom path provider instance
          val testDir = tmpTestDirectory("di_test")
          val pathProvider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "custom",
            )

          // WHEN: creating sink with dependency injection
          val sink = RotatingLogFileJsonSink(pathProvider)

          // Create and log a test line
          val timestamp = Instant.parse("2025-06-15T10:00:00Z")
          val logLine = createTestLogLine(timestamp)

          runBlocking {
            sink.logImpl(logLine)
          }

          // THEN: should use the injected path provider's configuration
          val expectedFile = testDir.resolve("custom.2025_06_15.log")
          expectedFile.exists() shouldBe true

          // Verify the sink is using the injected provider
          runBlocking {
            pathProvider.getCurrentFile()?.name shouldBe "custom.2025_06_15.log"
            pathProvider.getCurrentFileDate() shouldBe LocalDate(2025, 6, 15)
          }

          // Cleanup
          runBlocking {
            sink.close()
          }
          testDir.deleteRecursively()
        }
      }

      describe("content format") {
        it("writes logs as JSON lines") {
          // GIVEN: a sink and test log
          val testDir = tmpTestDirectory()
          val pathProvider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "json",
            )
          val sink = RotatingLogFileJsonSink(pathProvider)

          val timestamp = Instant.parse("2025-05-01T10:00:00Z")
          val logLine =
            createTestLogLine(
              timestamp,
              "Test message",
              listOf(
                Val("key1", ValType.STRING_USER_AGNOSTIC),
                Val(42, ValType.NUMBER_OF_NOTES),
              ),
            )

          // WHEN: logging
          runBlocking {
            sink.logImpl(logLine)
          }

          // THEN: content should be valid JSON
          val logFile = testDir.resolve("json.2025_05_01.log")
          val content = logFile.readText()

          // Verify it contains expected JSON elements
          content shouldContain "\"message\":\"Test message\""
          content shouldContain "\"level\":\"info\""
          content shouldContain "\"clazz\":\"TestClass\""

          // Cleanup
          runBlocking {
            sink.close()
          }
          testDir.deleteRecursively()
        }
      }
    }
  })

// Helper function to create test log lines
private fun createTestLogLine(
  timestamp: Instant,
  message: String = "Test message",
  values: List<Val> = emptyList(),
): OutDataLine {
  // Convert kotlinx.datetime.Instant to kotlin.time.Instant
  val kotlinTimeInstant = kotlin.time.Instant.fromEpochMilliseconds(timestamp.toEpochMilliseconds())

  return OutDataLine(
    sequenceMetadata =
      OutDataLine.SequenceMetadata(
        timestamp = kotlinTimeInstant,
        sequenceNumBackend = System.currentTimeMillis(),
      ),
    clazz = "TestClass",
    logLevel = LogLevel.INFO,
    message = message,
    values = values,
    threadInfo =
      ThreadInfo(
        name = "test-thread",
        id = 1,
      ),
    pid = 12345L,
  )
}
