package com.asgard.core.file

import com.asgard.core.out.impl.NoOpOutFactory
import com.asgard.core.testTools.tmpTestDir
import com.asgard.core.util.system
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.attribute.FileTime

@OptIn(ExperimentalKotest::class)
class LogCleanerImplIntegTest :
  AsgardDescribeSpec({

    describe("LogCleanerImplIntegTest").config(isIntegTestEnabled()) {
      val outFactory = NoOpOutFactory()
      val system = system()
      val logCleaner = LogCleanerImpl(outFactory, system)

      /**
       * Sets the modification time of a file to a specific timestamp.
       *
       * @param timeMillis The modification time in milliseconds since epoch
       */
      fun File.setModificationTimeMillis(timeMillis: Long) {
        Files.setLastModifiedTime(
          Paths.get(absoluteNormalizedPathStr),
          FileTime.fromMillis(timeMillis),
        )
      }

      /**
       * Creates a file with specific age in days.
       *
       * @param dir Parent directory
       * @param name File name
       * @param daysOld Age of the file in days (relative to current time)
       */
      fun createFileWithAge(
        dir: Directory,
        name: String,
        daysOld: Int,
      ): File {
        val file = dir.resolve(name)
        file.writeText("test content")
        val timeMillis = system.currentTimeMillis() - (daysOld * 24L * 60 * 60 * 1000)
        file.setModificationTimeMillis(timeMillis)
        return file
      }

      /**
       * Creates a recent file (less than 1 day old).
       */
      fun createRecentFile(
        dir: Directory,
        name: String,
      ): File {
        val file = dir.resolve(name)
        file.writeText("test content")
        return file
      }

      describe("LogCleaner") {
        it("SHOULD delete old log files and keep recent ones") {
          runBlocking {
            // GIVEN: Directory with old and recent files
            val testDir = tmpTestDir()

            val oldLog1 = createFileWithAge(testDir, "old1.log", 35)
            val oldLog2 = createFileWithAge(testDir, "old2.log.1", 40)
            val recentLog1 = createRecentFile(testDir, "recent1.log")
            val recentLog2 = createRecentFile(testDir, "recent2.log.5")

            // WHEN: Clean with default 30-day retention
            logCleaner.cleanLogs(listOf(testDir), 30)

            // THEN: Old files deleted, recent files kept
            oldLog1.exists() shouldBe false
            oldLog2.exists() shouldBe false
            recentLog1.exists() shouldBe true
            recentLog2.exists() shouldBe true
          }
        }

        it("SHOULD only delete files with target extensions") {
          runBlocking {
            // GIVEN: Directory with various old file types
            val testDir = tmpTestDir()

            val oldLog = createFileWithAge(testDir, "old.log", 35)
            val oldLogRotated1 = createFileWithAge(testDir, "old.log.1", 35)
            val oldLogRotated23 = createFileWithAge(testDir, "old.log.23", 35)
            val oldTxt = createFileWithAge(testDir, "old.txt", 35)
            val oldJson = createFileWithAge(testDir, "old.json", 35)
            val oldLogGz = createFileWithAge(testDir, "old.log.gz", 35)
            val oldLogZip = createFileWithAge(testDir, "old.log.zip", 35)

            // WHEN: Clean logs
            logCleaner.cleanLogs(listOf(testDir), 30)

            // THEN: Only .log and .log.[NUMBER] deleted, compressed formats kept
            oldLog.exists() shouldBe false
            oldLogRotated1.exists() shouldBe false
            oldLogRotated23.exists() shouldBe false
            oldTxt.exists() shouldBe true
            oldJson.exists() shouldBe true
            oldLogGz.exists() shouldBe true
            oldLogZip.exists() shouldBe true
          }
        }

        it("SHOULD clean multiple directories") {
          runBlocking {
            // GIVEN: Two directories with old files
            val testDir1 = tmpTestDir()
            val testDir2 = tmpTestDir()

            val oldLog1 = createFileWithAge(testDir1, "old1.log", 35)
            val oldLog2 = createFileWithAge(testDir2, "old2.log", 40)

            // WHEN: Clean both directories
            logCleaner.cleanLogs(listOf(testDir1, testDir2), 30)

            // THEN: Files in both directories deleted
            oldLog1.exists() shouldBe false
            oldLog2.exists() shouldBe false
          }
        }

        it("SHOULD respect custom retention period") {
          runBlocking {
            // GIVEN: Files with different ages
            val testDir = tmpTestDir()

            val file10DaysOld = createFileWithAge(testDir, "file10.log", 10)
            val file45DaysOld = createFileWithAge(testDir, "file45.log", 45)

            // WHEN: Clean with 20-day retention
            logCleaner.cleanLogs(listOf(testDir), retentionDays = 20)

            // THEN: 45-day file deleted, 10-day file kept
            file10DaysOld.exists() shouldBe true
            file45DaysOld.exists() shouldBe false
          }
        }

        it("SHOULD complete successfully with empty directory") {
          runBlocking {
            // GIVEN: Empty directory
            val emptyDir = tmpTestDir()

            // WHEN: Clean empty directory
            logCleaner.cleanLogs(listOf(emptyDir), 30)

            // THEN: Should complete without errors
            emptyDir.exists() shouldBe true
          }
        }

        it("SHOULD handle rotated log files with various numbers") {
          runBlocking {
            // GIVEN: Directory with various rotated log file patterns
            val testDir = tmpTestDir()

            val oldRotated1 = createFileWithAge(testDir, "app.log.1", 35)
            val oldRotated2 = createFileWithAge(testDir, "app.log.2", 35)
            val oldRotated10 = createFileWithAge(testDir, "app.log.10", 35)
            val oldRotated999 = createFileWithAge(testDir, "app.log.999", 35)
            val recentRotated5 = createRecentFile(testDir, "app.log.5")

            // WHEN: Clean logs
            logCleaner.cleanLogs(listOf(testDir), 30)

            // THEN: Old rotated logs deleted, recent kept
            oldRotated1.exists() shouldBe false
            oldRotated2.exists() shouldBe false
            oldRotated10.exists() shouldBe false
            oldRotated999.exists() shouldBe false
            recentRotated5.exists() shouldBe true
          }
        }

        it("SHOULD NOT match invalid rotated log patterns") {
          runBlocking {
            // GIVEN: Directory with files that look like rotated logs but aren't
            val testDir = tmpTestDir()

            // Non-numeric suffix
            val logAbc = createFileWithAge(testDir, "app.log.abc", 35)
            // Mixed alphanumeric suffix
            val logMixed = createFileWithAge(testDir, "app.log.1a", 35)
            val logMixed2 = createFileWithAge(testDir, "app.log.a1", 35)
            // Compressed formats (should not be treated as rotated logs)
            val logGz = createFileWithAge(testDir, "app.log.gz", 35)
            val logZip = createFileWithAge(testDir, "app.log.zip", 35)
            // Double extension patterns
            val logTxtNumber = createFileWithAge(testDir, "app.txt.1", 35)
            val logJsonNumber = createFileWithAge(testDir, "app.json.5", 35)

            // WHEN: Clean logs
            logCleaner.cleanLogs(listOf(testDir), 30)

            // THEN: None of these invalid patterns should be deleted
            logAbc.exists() shouldBe true
            logMixed.exists() shouldBe true
            logMixed2.exists() shouldBe true
            logGz.exists() shouldBe true
            logZip.exists() shouldBe true
            logTxtNumber.exists() shouldBe true
            logJsonNumber.exists() shouldBe true
          }
        }

        it("SHOULD delete valid rotated log patterns .log.NUMBER") {
          runBlocking {
            // GIVEN: Directory with valid rotated log patterns
            val testDir = tmpTestDir()

            val logNum0 = createFileWithAge(testDir, "app.log.0", 35)
            val logNum1 = createFileWithAge(testDir, "app.log.1", 35)
            val logNum9 = createFileWithAge(testDir, "app.log.9", 35)
            val logNum10 = createFileWithAge(testDir, "app.log.10", 35)
            val logNum99 = createFileWithAge(testDir, "app.log.99", 35)
            val logNum100 = createFileWithAge(testDir, "app.log.100", 35)

            // WHEN: Clean logs
            logCleaner.cleanLogs(listOf(testDir), 30)

            // THEN: All valid rotated log patterns should be deleted
            logNum0.exists() shouldBe false
            logNum1.exists() shouldBe false
            logNum9.exists() shouldBe false
            logNum10.exists() shouldBe false
            logNum99.exists() shouldBe false
            logNum100.exists() shouldBe false
          }
        }

        it("SHOULD not delete files in subdirectories") {
          runBlocking {
            // GIVEN: Directory with subdirectory containing old file
            val testDir = tmpTestDir()
            val subDir = testDir.resolveDirectory("subdir").mkdirs()

            val oldLogInMain = createFileWithAge(testDir, "main.log", 35)
            val oldLogInSub = createFileWithAge(subDir, "sub.log", 35)

            // WHEN: Clean main directory
            logCleaner.cleanLogs(listOf(testDir), 30)

            // THEN: Main directory file deleted, subdirectory file kept
            oldLogInMain.exists() shouldBe false
            oldLogInSub.exists() shouldBe true
          }
        }

        it("SHOULD throw IllegalArgumentException for retentionDays <= 0") {
          runBlocking {
            // GIVEN: Valid directory
            val testDir = tmpTestDir()

            // WHEN/THEN: Should throw for zero retention
            shouldThrow<IllegalArgumentException> {
              logCleaner.cleanLogs(listOf(testDir), retentionDays = 0)
            }

            // WHEN/THEN: Should throw for negative retention
            shouldThrow<IllegalArgumentException> {
              logCleaner.cleanLogs(listOf(testDir), retentionDays = -1)
            }
          }
        }
      }
    }
  })
