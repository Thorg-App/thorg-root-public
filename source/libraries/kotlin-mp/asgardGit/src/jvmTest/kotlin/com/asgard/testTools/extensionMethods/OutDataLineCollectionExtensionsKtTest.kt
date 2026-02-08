@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.testTools.extensionMethods

import com.asgard.core.out.LogLevel
import com.asgard.core.out.ThreadInfo
import com.asgard.core.out.data.OutDataLine
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import kotlin.time.Instant

class OutDataLineCollectionExtensionsKtTest :
  DescribeSpec({

    describe("assertContain") {

      val testLines =
        listOf(
          OutDataLine(
            sequenceMetadata =
              OutDataLine.SequenceMetadata(
                timestamp = Instant.parse("2025-01-01T12:00:00Z"),
                sequenceNumBackend = 1,
              ),
            clazz = "kotlin.String",
            logLevel = LogLevel.INFO,
            message = "msg-1: This is a test log ",
            values = emptyList(),
            threadInfo = ThreadInfo("main", 1),
            pid = 12345L,
          ),
          OutDataLine(
            sequenceMetadata =
              OutDataLine.SequenceMetadata(
                timestamp = Instant.parse("2025-01-01T12:01:00Z"),
                sequenceNumBackend = 2,
              ),
            clazz = "kotlin.Int",
            logLevel = LogLevel.ERROR,
            message = "msg-2: Another log message",
            values = emptyList(),
            threadInfo = ThreadInfo("main", 1),
            pid = 12345L,
          ),
        )

      it("does not throw when the line is present") {
        testLines.assertContain("msg-1")
        testLines.assertContain("msg-2")
        testLines.assertContain("info")
      }

      it("throws when the line is not present") {
        shouldThrow<AssertionError> {
          testLines.assertContain("msg-3")
        }

        shouldThrow<AssertionError> {
          testLines.assertContain("DEBUG")
        }
      }
    }
  })
