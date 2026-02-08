package com.thorg.core.visitHistory.integ.visitHistoryFile

import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.core.testTools.tmpFileInOutDirectory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.visitHistory.data.VisitPair
import com.thorg.core.visitHistory.impl.persistence.VisitHistoryFile
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

@OptIn(ExperimentalKotest::class)
class VisitHistoryFileIntegTest :
  AsgardDescribeSpec({

    describe("VisitHistoryFileIntegTest").config(enabledIf = { isIntegTestEnabled() }) {

      val outForVisitFile = outFactory.getOutForClass(VisitHistoryFile::class)

      describe("readLastVisitPair") {
        it("should work when there is an empty line at the end") {
          // Arrange
          val testFile = tmpFileInOutDirectory()

          val visitPair = VisitPair(focusTimestampMillis = 1234567890L, durationOfVisitMillis = 5000L)
          val content = "${visitPair.compactSerialized()}\n\n"
          testFile.writeText(content)

          val visitHistoryFile =
            VisitHistoryFile(
              testFile,
              "testNoteId",
              outForVisitFile,
            )

          // Act
          val result = visitHistoryFile.readLastVisitPair()

          // Assert
          result shouldBe visitPair

          // Cleanup
          testFile.delete()
        }

        it("should work when there no empty line at the end") {
          // Arrange
          val testFile = tmpFileInOutDirectory()

          val visitPair = VisitPair(focusTimestampMillis = 9876543210L, durationOfVisitMillis = 3000L)
          val content = visitPair.compactSerialized()
          testFile.writeText(content)

          val visitHistoryFile = VisitHistoryFile(testFile, "testNoteId", outForVisitFile)

          // Act
          val result = visitHistoryFile.readLastVisitPair()

          // Assert
          result shouldBe visitPair

          // Cleanup
          testFile.delete()
        }

        it("should return the last valid pair when there are multiple pairs with empty lines") {
          // Arrange
          val testFile = tmpFileInOutDirectory()

          val firstPair = VisitPair(focusTimestampMillis = 1000L, durationOfVisitMillis = 500L)
          val secondPair = VisitPair(focusTimestampMillis = 2000L, durationOfVisitMillis = 500L)
          val thirdPair = VisitPair(focusTimestampMillis = 3000L, durationOfVisitMillis = 1000L)

          val content =
            """
            ${firstPair.compactSerialized()}

            ${secondPair.compactSerialized()}

            ${thirdPair.compactSerialized()}


            """.trimIndent()
          testFile.writeText(content)

          val visitHistoryFile = VisitHistoryFile(testFile, "testNoteId", outForVisitFile)

          // Act
          val result = visitHistoryFile.readLastVisitPair()

          // Assert
          result shouldBe thirdPair

          // Cleanup
          testFile.delete()
        }

        it("should throw if there is no last pair that aligns with visit pair format") {
          // Arrange
          val testFile = tmpFileInOutDirectory()

          val content = "invalid content\n"
          testFile.writeText(content)

          val visitHistoryFile = VisitHistoryFile(testFile, "testNoteId", outForVisitFile)

          // Act & Assert
          val exception =
            shouldThrow<AsgardFileException> {
              visitHistoryFile.readLastVisitPair()
            }

          exception.message shouldContain "Failed to parse last visit pair from file line"

          // Cleanup
          testFile.delete()
        }

        it("should throw if file is empty") {
          // Arrange
          val testFile = tmpFileInOutDirectory()

          testFile.writeText("")

          val visitHistoryFile = VisitHistoryFile(testFile, "testNoteId", outForVisitFile)

          // Act & Assert
          val exception =
            shouldThrow<AsgardFileException> {
              visitHistoryFile.readLastVisitPair()
            }

          exception.message shouldContain "No valid visit pair found in file"

          // Cleanup
          testFile.delete()
        }

        it("should throw if file contains only empty lines") {
          // Arrange
          val testFile = tmpFileInOutDirectory()

          testFile.writeText("\n\n\n   \n\t\n")

          val visitHistoryFile = VisitHistoryFile(testFile, "testNoteId", outForVisitFile)

          // Act & Assert
          val exception =
            shouldThrow<AsgardFileException> {
              visitHistoryFile.readLastVisitPair()
            }

          exception.message shouldContain "No valid visit pair found in file"

          // Cleanup
          testFile.delete()
        }

        it("should throw if file does not exist") {
          // Arrange
          val nonExistentFile = tmpFileInOutDirectory()
          nonExistentFile.delete() // Ensure it doesn't exist

          val visitHistoryFile = VisitHistoryFile(nonExistentFile, "testNoteId", outForVisitFile)

          // Act & Assert
          val exception =
            shouldThrow<AsgardFileException> {
              visitHistoryFile.readLastVisitPair()
            }

          exception.message shouldContain "file_does_not_exist"
        }
      }

      describe("appendVisitPair") {
        it("should append pairs with trailing newline and maintain compactness") {
          // Arrange
          val testFile = tmpFileInOutDirectory()
          val visitHistoryFile = VisitHistoryFile(testFile, "testNoteId", outForVisitFile)

          val firstPair = VisitPair(focusTimestampMillis = 1000L, durationOfVisitMillis = 500L)
          val secondPair = VisitPair(focusTimestampMillis = 2000L, durationOfVisitMillis = 1000L)

          // Act
          visitHistoryFile.appendVisitPair(firstPair)
          visitHistoryFile.appendVisitPair(secondPair)

          // Assert
          val fileContent = testFile.readText()
          val expectedContent = "${firstPair.compactSerialized()}\n${secondPair.compactSerialized()}\n"

          // Verify exact format: compact with trailing newline
          fileContent shouldBe expectedContent

          // File should end with newline
          fileContent.last() shouldBe '\n'

          // Should have exactly 2 non-empty lines (no extra blank lines between pairs)
          val lines = fileContent.lines().filter { it.isNotEmpty() }
          lines.size shouldBe 2

          // Verify content of each line
          lines[0] shouldBe firstPair.compactSerialized()
          lines[1] shouldBe secondPair.compactSerialized()

          // Cleanup
          testFile.delete()
        }

        it("should reject overlapping pairs") {
          // Arrange
          val testFile = tmpFileInOutDirectory()
          val visitHistoryFile = VisitHistoryFile(testFile, "testNoteId", outForVisitFile)

          // First pair: focus at 1000, duration 2000 -> unfocus at 3000
          val firstPair = VisitPair(focusTimestampMillis = 1000L, durationOfVisitMillis = 2000L)
          // Second pair: focus at 2000, which is BEFORE the unfocus of first pair (3000)
          val overlappingPair = VisitPair(focusTimestampMillis = 2000L, durationOfVisitMillis = 500L)

          // Act
          visitHistoryFile.appendVisitPair(firstPair)

          // Assert - should throw when trying to append overlapping pair
          shouldThrow<AsgardVerifyException> {
            visitHistoryFile.appendVisitPair(overlappingPair)
          }

          // Cleanup
          testFile.delete()
        }

        it("should accept non-overlapping pairs") {
          // Arrange
          val testFile = tmpFileInOutDirectory()
          val visitHistoryFile = VisitHistoryFile(testFile, "testNoteId", outForVisitFile)

          // First pair: focus at 1000, duration 1000 -> unfocus at 2000
          val firstPair = VisitPair(focusTimestampMillis = 1000L, durationOfVisitMillis = 1000L)
          // Second pair: focus at 2000, which is exactly at the unfocus of first pair (valid)
          val secondPair = VisitPair(focusTimestampMillis = 2000L, durationOfVisitMillis = 500L)
          // Third pair: focus at 3000, which is after the unfocus of second pair (2500)
          val thirdPair = VisitPair(focusTimestampMillis = 3000L, durationOfVisitMillis = 1000L)

          // Act - all should succeed
          visitHistoryFile.appendVisitPair(firstPair)
          visitHistoryFile.appendVisitPair(secondPair)
          visitHistoryFile.appendVisitPair(thirdPair)

          // Assert
          val pairs = visitHistoryFile.readAllVisitPairs()
          pairs.size shouldBe 3
          pairs[0] shouldBe firstPair
          pairs[1] shouldBe secondPair
          pairs[2] shouldBe thirdPair

          // Cleanup
          testFile.delete()
        }
      }

      describe("readAllVisitPairs") {
        it("should read all pairs from file") {
          // Arrange
          val testFile = tmpFileInOutDirectory()
          val visitHistoryFile = VisitHistoryFile(testFile, "testNoteId", outForVisitFile)

          val firstPair = VisitPair(focusTimestampMillis = 1000L, durationOfVisitMillis = 500L)
          val secondPair = VisitPair(focusTimestampMillis = 2000L, durationOfVisitMillis = 1000L)
          val thirdPair = VisitPair(focusTimestampMillis = 4000L, durationOfVisitMillis = 2000L)

          visitHistoryFile.appendVisitPair(firstPair)
          visitHistoryFile.appendVisitPair(secondPair)
          visitHistoryFile.appendVisitPair(thirdPair)

          // Act
          val pairs = visitHistoryFile.readAllVisitPairs()

          // Assert
          pairs.size shouldBe 3
          pairs[0] shouldBe firstPair
          pairs[1] shouldBe secondPair
          pairs[2] shouldBe thirdPair

          // Cleanup
          testFile.delete()
        }
      }
    }
  })
