@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.sink.core.rotating

import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.sink.core.file.rotating.RotatingLogFilePathProviderImpl
import com.asgard.core.util.env
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.*
import kotlin.time.Duration.Companion.days

class RotatingLogFilePathProviderImplTest :
  AsgardDescribeSpec({

    describe("RotatingLogFilePathProviderImpl") {

      describe("file path management") {
        it("provides same file for timestamps on same date") {
          // GIVEN: a path provider
          val testDir = tmpTestDirectory("same_date")
          val provider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "test",
            )

          // WHEN: requesting files for timestamps on the same date
          val timestamp1 = Instant.parse("2025-01-15T10:00:00Z")
          val timestamp2 = Instant.parse("2025-01-15T15:00:00Z")
          val timestamp3 = Instant.parse("2025-01-15T23:59:59Z")

          val file1 = runBlocking { provider.getFileForTimestamp(timestamp1) }
          val file2 = runBlocking { provider.getFileForTimestamp(timestamp2) }
          val file3 = runBlocking { provider.getFileForTimestamp(timestamp3) }

          // THEN: all should be the same file
          file1.absoluteNormalizedPathStr shouldBe file2.absoluteNormalizedPathStr
          file2.absoluteNormalizedPathStr shouldBe file3.absoluteNormalizedPathStr
          file1.name shouldBe "test.2025_01_15.log"

          // Cleanup
          testDir.deleteRecursively()
        }

        it("provides different files for different dates") {
          // GIVEN: a path provider
          val testDir = tmpTestDirectory("different_dates")
          val provider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "logs",
            )

          // WHEN: requesting files for timestamps on different dates
          val timestamp1 = Instant.parse("2025-01-15T23:59:59Z")
          val timestamp2 = Instant.parse("2025-01-16T00:00:00Z")

          val file1 = runBlocking { provider.getFileForTimestamp(timestamp1) }
          val file2 = runBlocking { provider.getFileForTimestamp(timestamp2) }

          // THEN: should be different files
          file1.absoluteNormalizedPathStr shouldNotBe file2.absoluteNormalizedPathStr
          file1.name shouldBe "logs.2025_01_15.log"
          file2.name shouldBe "logs.2025_01_16.log"

          // Cleanup
          testDir.deleteRecursively()
        }

        it("caches current file efficiently") {
          // GIVEN: a path provider
          val testDir = tmpTestDirectory("caching")
          val provider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "cache",
            )

          val timestamp = Instant.parse("2025-02-20T10:00:00Z")

          // WHEN: requesting the same timestamp multiple times
          val file1 = runBlocking { provider.getFileForTimestamp(timestamp) }
          val file2 = runBlocking { provider.getFileForTimestamp(timestamp) }
          val file3 = runBlocking { provider.getFileForTimestamp(timestamp) }

          // THEN: should return the same cached file instance
          file1 shouldBe file2
          file2 shouldBe file3

          // Cleanup
          testDir.deleteRecursively()
        }
      }

      describe("timezone handling") {
        it("uses UTC timezone for date determination") {
          // GIVEN: a provider instance
          val testDir = tmpTestDirectory("utc_verification")
          val provider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "logs",
            )

          // This timestamp is 2025-01-15 23:00 UTC
          // In other timezones this would be:
          // - America/New_York (UTC-5): January 15, 18:00 -> Same date
          // - Asia/Tokyo (UTC+9): January 16, 08:00 -> Different date
          // But we always use UTC, so it should always be January 15
          val timestamp = Instant.parse("2025-01-15T23:00:00Z")

          // WHEN: requesting file for this timestamp
          val file = runBlocking { provider.getFileForTimestamp(timestamp) }

          // THEN: file should use UTC date (January 15)
          file.name shouldBe "logs.2025_01_15.log"

          // Cleanup
          testDir.deleteRecursively()
        }

        it("handles UTC midnight boundary correctly") {
          val testDir = tmpTestDirectory("midnight_boundary")
          val provider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "logs",
            )

          // One millisecond before midnight UTC
          val beforeMidnight = Instant.parse("2025-01-15T23:59:59.999Z")
          val fileBefore = runBlocking { provider.getFileForTimestamp(beforeMidnight) }
          fileBefore.name shouldBe "logs.2025_01_15.log"

          // Exactly at midnight UTC
          val atMidnight = Instant.parse("2025-01-16T00:00:00.000Z")
          val fileAt = runBlocking { provider.getFileForTimestamp(atMidnight) }
          fileAt.name shouldBe "logs.2025_01_16.log"

          // One millisecond after midnight UTC
          val afterMidnight = Instant.parse("2025-01-16T00:00:00.001Z")
          val fileAfter = runBlocking { provider.getFileForTimestamp(afterMidnight) }
          fileAfter.name shouldBe "logs.2025_01_16.log"

          // Verify we get different files for different dates
          fileBefore.name shouldNotBe fileAt.name
          fileAt.name shouldBe fileAfter.name

          testDir.deleteRecursively()
        }

        it("handles year boundary correctly") {
          val testDir = tmpTestDirectory("year_boundary")
          val provider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "logs",
            )

          // Last day of year
          val lastDay = Instant.parse("2024-12-31T23:59:59Z")
          val fileLast = runBlocking { provider.getFileForTimestamp(lastDay) }
          fileLast.name shouldBe "logs.2024_12_31.log"

          // First day of new year
          val firstDay = Instant.parse("2025-01-01T00:00:00Z")
          val fileFirst = runBlocking { provider.getFileForTimestamp(firstDay) }
          fileFirst.name shouldBe "logs.2025_01_01.log"

          testDir.deleteRecursively()
        }
      }

      describe("state management") {
        it("tracks current file and date correctly") {
          // GIVEN: a path provider
          val testDir = tmpTestDirectory("state")
          val provider =
            RotatingLogFilePathProviderImpl(
              logDirectory = testDir,
              filePrefix = "state",
            )

          // Initially no current file
          runBlocking {
            provider.getCurrentFile() shouldBe null
            provider.getCurrentFileDate() shouldBe null
          }

          // WHEN: requesting a file
          val timestamp = Instant.parse("2025-03-10T15:30:00Z")
          runBlocking {
            provider.getFileForTimestamp(timestamp)
          }

          // THEN: current file and date should be set
          runBlocking {
            provider.getCurrentFile() shouldNotBe null
            provider.getCurrentFileDate() shouldBe LocalDate(2025, 3, 10)
          }

          // WHEN: requesting file for a different date
          val nextDayTimestamp = timestamp + 1.days
          runBlocking {
            provider.getFileForTimestamp(nextDayTimestamp)
          }

          // THEN: current date should be updated
          runBlocking {
            provider.getCurrentFileDate() shouldBe LocalDate(2025, 3, 11)
          }

          // WHEN: closing the provider
          runBlocking {
            provider.close()
          }

          // THEN: state should be cleared
          runBlocking {
            provider.getCurrentFile() shouldBe null
            provider.getCurrentFileDate() shouldBe null
          }

          // Cleanup
          testDir.deleteRecursively()
        }
      }
    }
  })

// Helper function to create temporary test directories
private fun tmpTestDirectory(namePrefix: String = "path_provider_test"): com.asgard.core.file.Directory {
  val baseDir =
    filePath(
      env("THORG_ROOT"),
      ".out",
      "tmp",
      "${namePrefix}_${System.currentTimeMillis()}",
    )
  return directory(baseDir.absoluteNormalizedPathStr).mkdirs()
}
