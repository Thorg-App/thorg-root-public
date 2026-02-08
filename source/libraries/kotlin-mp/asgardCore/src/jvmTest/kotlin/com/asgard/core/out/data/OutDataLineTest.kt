@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.data

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.ThreadInfo
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Instant

class OutDataLineTest :
  AsgardDescribeSpec({

    describe("OutDataLine.compareTo") {

      describe("timestamp comparison") {
        it("should return negative when this timestamp is earlier") {
          val earlier =
            createOutDataLine(
              timestamp = Instant.parse("2024-01-01T10:00:00Z"),
              sequenceNumBackend = 1L,
            )
          val later =
            createOutDataLine(
              timestamp = Instant.parse("2024-01-01T11:00:00Z"),
              sequenceNumBackend = 2L,
            )

          val result = earlier.compareTo(later)
          (result < 0) shouldBe true // Earlier should be less than later
        }

        it("should return positive when this timestamp is later") {
          val earlier =
            createOutDataLine(
              timestamp = Instant.parse("2024-01-01T10:00:00Z"),
              sequenceNumBackend = 1L,
            )
          val later =
            createOutDataLine(
              timestamp = Instant.parse("2024-01-01T11:00:00Z"),
              sequenceNumBackend = 2L,
            )

          val result = later.compareTo(earlier)
          (result > 0) shouldBe true // Later should be greater than earlier
        }

        it("should return zero when timestamps are exactly equal and same sequence number") {
          val timestamp = Instant.parse("2024-01-01T10:00:00Z")
          val line1 =
            createOutDataLine(
              timestamp = timestamp,
              sequenceNumBackend = 5L,
            )
          val line2 =
            createOutDataLine(
              timestamp = timestamp,
              sequenceNumBackend = 5L,
            )

          line1.compareTo(line2) shouldBe 0
        }
      }

      describe("sequence number comparison when timestamps are equal") {
        val sameTimestamp = Instant.parse("2024-01-01T10:00:00Z")

        it("should compare backend sequence numbers when timestamps are equal") {
          val line1 =
            createOutDataLine(
              timestamp = sameTimestamp,
              sequenceNumBackend = 10L,
            )
          val line2 =
            createOutDataLine(
              timestamp = sameTimestamp,
              sequenceNumBackend = 20L,
            )

          (line1.compareTo(line2) < 0) shouldBe true // 10 < 20, so negative
          (line2.compareTo(line1) > 0) shouldBe true // 20 > 10, so positive
        }

        it("should compare backend sequence numbers correctly (2)") {
          val line1 =
            createOutDataLine(
              timestamp = sameTimestamp,
              sequenceNumBackend = 15L,
            )
          val line2 =
            createOutDataLine(
              timestamp = sameTimestamp,
              sequenceNumBackend = 25L,
            )

          (line1.compareTo(line2) < 0) shouldBe true // 15 < 25, so negative
          (line2.compareTo(line1) > 0) shouldBe true // 25 > 15, so positive
        }
      }

      describe("non-zero comparison for different objects with same timestamps") {
        val sameTimestamp = Instant.parse("2024-01-01T10:00:00Z")

        it("should never return 0 for different objects with same timestamp but different sequence numbers") {
          val line1 =
            createOutDataLine(
              timestamp = sameTimestamp,
              sequenceNumBackend = 100L,
              message = "First message",
            )
          val line2 =
            createOutDataLine(
              timestamp = sameTimestamp,
              sequenceNumBackend = 200L,
              message = "Second message",
            )

          val comparison = line1.compareTo(line2)
          (comparison < 0) shouldBe true // Should not be 0 to avoid deduplication in ConcurrentSkipListSet
        }

        it("should maintain consistent ordering for multiple sequence numbers") {
          val backendLine1 =
            createOutDataLine(
              timestamp = sameTimestamp,
              sequenceNumBackend = 50L,
            )
          val backendLine2 =
            createOutDataLine(
              timestamp = sameTimestamp,
              sequenceNumBackend = 100L,
            )
          val backendLine3 =
            createOutDataLine(
              timestamp = sameTimestamp,
              sequenceNumBackend = 75L,
            )

          // Backend lines should maintain consistent ordering
          (backendLine1.compareTo(backendLine2) < 0) shouldBe true // 50 < 100
          (backendLine2.compareTo(backendLine1) > 0) shouldBe true // 100 > 50

          // Additional ordering checks
          (backendLine1.compareTo(backendLine3) < 0) shouldBe true // 50 < 75
          (backendLine3.compareTo(backendLine1) > 0) shouldBe true // 75 > 50
        }
      }

      describe("edge cases") {
        it("should handle identical objects") {
          val line =
            createOutDataLine(
              timestamp = Instant.parse("2024-01-01T10:00:00Z"),
              sequenceNumBackend = 42L,
            )

          line.compareTo(line) shouldBe 0
        }

        it("should handle very large sequence number differences") {
          val line1 =
            createOutDataLine(
              timestamp = Instant.parse("2024-01-01T10:00:00Z"),
              sequenceNumBackend = 1L,
            )
          val line2 =
            createOutDataLine(
              timestamp = Instant.parse("2024-01-01T10:00:00Z"),
              sequenceNumBackend = Long.MAX_VALUE,
            )

          val comparison = line1.compareTo(line2)
          (comparison < 0) shouldBe true // 1 < Long.MAX_VALUE, so negative
        }

        it("should maintain transitivity property") {
          val early =
            createOutDataLine(
              timestamp = Instant.parse("2024-01-01T09:00:00Z"),
              sequenceNumBackend = 1L,
            )
          val middle =
            createOutDataLine(
              timestamp = Instant.parse("2024-01-01T10:00:00Z"),
              sequenceNumBackend = 2L,
            )
          val late =
            createOutDataLine(
              timestamp = Instant.parse("2024-01-01T11:00:00Z"),
              sequenceNumBackend = 3L,
            )

          // If early < middle and middle < late, then early < late
          (early.compareTo(middle) < 0) shouldBe true
          (middle.compareTo(late) < 0) shouldBe true
          (early.compareTo(late) < 0) shouldBe true
        }
      }
    }
  })

private fun createOutDataLine(
  timestamp: Instant,
  sequenceNumBackend: Long,
  clazz: String = "TestClass",
  logLevel: LogLevel = LogLevel.INFO,
  message: String = "Test message",
  values: List<Val> = listOf(Val("test", ValType.STRING_USER_AGNOSTIC)),
  threadInfo: ThreadInfo? = ThreadInfo("main", 1),
  pid: Long = 12345L,
): OutDataLine =
  OutDataLine(
    sequenceMetadata =
      OutDataLine.SequenceMetadata(
        timestamp = timestamp,
        sequenceNumBackend = sequenceNumBackend,
      ),
    clazz = clazz,
    logLevel = logLevel,
    message = message,
    values = values,
    threadInfo = threadInfo,
    pid = pid,
  )
