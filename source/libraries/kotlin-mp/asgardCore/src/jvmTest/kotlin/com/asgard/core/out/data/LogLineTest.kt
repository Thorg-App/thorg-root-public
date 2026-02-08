@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.data

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.ThreadInfo
import com.asgard.testTools.AsgardKoTestRunner
import io.kotest.core.spec.style.DescribeSpec
import kotlin.test.assertEquals
import kotlin.time.Instant

class LogLineTest :
  DescribeSpec({

    describe("LogLineSerializer") {
      val outDataLine =
        OutDataLine(
          OutDataLine.SequenceMetadata(
            Instant.parse("1970-01-01T00:12:00Z"),
            17,
          ),
          "LogLineTest",
          LogLevel.INFO,
          "Test message",
          listOf(
            Val("value1", ValType.STRING_USER_AGNOSTIC),
            Val("value2", ValType.STRING_USER_AGNOSTIC),
          ),
          ThreadInfo("main", 1),
          pid = 12345L,
        )

      val logLine = LogLine.fromOutDataLine(outDataLine)

      val serializedOutDataLine =
        "{\"level\":\"info\",\"log_level\":\"info\",\"clazz\":\"LogLineTest\",\"message\":\"Test message\",\"values\":[{\"value\":\"value1\",\"type\":\"STRING_USER_AGNOSTIC\"},{\"value\":\"value2\",\"type\":\"STRING_USER_AGNOSTIC\"}],\"sequenceNum\":17,\"timestamp\":\"1970-01-01T00:12:00Z\",\"origin\":\"server\",\"thread\":{\"name\":\"main\",\"id\":1},\"pid\":12345}"

      it("serializeLogLine") {
        assertEquals(
          serializedOutDataLine,
          outDataLine.toJson(),
        )
      }

      it("deserialize") {
        assertEquals(
          logLine,
          LogLine.fromJson(serializedOutDataLine),
        )
      }
    }

    describe("LogLineSerializer with null thread info") {
      val outDataLine =
        OutDataLine(
          OutDataLine.SequenceMetadata(
            Instant.parse("1970-01-01T00:12:00Z"),
            17,
          ),
          "LogLineTest",
          LogLevel.INFO,
          "Test message",
          listOf(
            Val("value1", ValType.STRING_USER_AGNOSTIC),
            Val("value2", ValType.STRING_USER_AGNOSTIC),
          ),
          null,
          pid = 12345L,
        )

      val logLine = LogLine.fromOutDataLine(outDataLine)

      val serializedOutDataLine =
        "{\"level\":\"info\",\"log_level\":\"info\",\"clazz\":\"LogLineTest\",\"message\":\"Test message\",\"values\":[{\"value\":\"value1\",\"type\":\"STRING_USER_AGNOSTIC\"},{\"value\":\"value2\",\"type\":\"STRING_USER_AGNOSTIC\"}],\"sequenceNum\":17,\"timestamp\":\"1970-01-01T00:12:00Z\",\"origin\":\"server\",\"pid\":12345}"

      it("serializeLogLine") {
        assertEquals(
          serializedOutDataLine,
          outDataLine.toJson(),
        )
      }

      it("deserialize") {
        assertEquals(
          logLine,
          LogLine.fromJson(serializedOutDataLine),
        )
      }
    }
  })

fun main(args: Array<String>) {
  AsgardKoTestRunner.run(LogLineTest::class)
}
