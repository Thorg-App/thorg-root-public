@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.sink.core.console.util

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.ANSIColors
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldEndWith
import io.kotest.matchers.string.shouldStartWith
import kotlin.time.Clock

class ConsoleOutUtilsTest :
  AsgardDescribeSpec({
    describe("formatMessageAsJson") {
      it("should format OutDataLine as JSON with color") {
        // GIVEN
        val outDataLine =
          OutDataLine(
            sequenceMetadata =
              OutDataLine.SequenceMetadata(
                timestamp = Clock.System.now(),
                sequenceNumBackend = 42,
              ),
            clazz = "com.example.TestClass",
            logLevel = LogLevel.INFO,
            message = "test_message",
            values = listOf(Val("test_value", ValType.FILE_NAME)),
            pid = 12345L,
          )

        // WHEN
        val result = ConsoleOutUtils.formatMessageAsJson(outDataLine)

        // THEN
        // Should start with default color (empty for INFO) and end with RESET
        result shouldEndWith ANSIColors.RESET

        // Should contain JSON structure
        result shouldContain "\"message\":\"test_message\""
        result shouldContain "\"level\":\"info\""
        result shouldContain "\"log_level\":\"info\""
        result shouldContain "\"clazz\":\"com.example.TestClass\""
        result shouldContain "\"sequenceNum\":42"
      }

      it("should apply RED color for ERROR log level") {
        // GIVEN
        val outDataLine =
          OutDataLine(
            sequenceMetadata =
              OutDataLine.SequenceMetadata(
                timestamp = Clock.System.now(),
                sequenceNumBackend = 1,
              ),
            clazz = "com.example.ErrorClass",
            logLevel = LogLevel.ERROR,
            message = "error_message",
            values = emptyList(),
            pid = 12345L,
          )

        // WHEN
        val result = ConsoleOutUtils.formatMessageAsJson(outDataLine)

        // THEN
        result shouldStartWith ANSIColors.RED
        result shouldEndWith ANSIColors.RESET
        result shouldContain "\"level\":\"error\""
      }

      it("should apply ORANGE color for WARN log level") {
        // GIVEN
        val outDataLine =
          OutDataLine(
            sequenceMetadata =
              OutDataLine.SequenceMetadata(
                timestamp = Clock.System.now(),
                sequenceNumBackend = 1,
              ),
            clazz = "com.example.WarnClass",
            logLevel = LogLevel.WARN,
            message = "warning_message",
            values = emptyList(),
            pid = 12345L,
          )

        // WHEN
        val result = ConsoleOutUtils.formatMessageAsJson(outDataLine)

        // THEN
        result shouldStartWith ANSIColors.ORANGE
        result shouldEndWith ANSIColors.RESET
        result shouldContain "\"level\":\"warn\""
      }

      it("should apply BLUE color for INFO_HIGHLIGHT log level") {
        // GIVEN
        val outDataLine =
          OutDataLine(
            sequenceMetadata =
              OutDataLine.SequenceMetadata(
                timestamp = Clock.System.now(),
                sequenceNumBackend = 1,
              ),
            clazz = "com.example.HighlightClass",
            logLevel = LogLevel.INFO_HIGHLIGHT,
            message = "highlight_message",
            values = emptyList(),
            pid = 12345L,
          )

        // WHEN
        val result = ConsoleOutUtils.formatMessageAsJson(outDataLine)

        // THEN
        result shouldStartWith ANSIColors.BLUE
        result shouldEndWith ANSIColors.RESET
        result shouldContain "\"level\":\"info\""
        result shouldContain "\"log_level\":\"info_highlight\""
      }

      it("should apply GRAY color for DEBUG log level") {
        // GIVEN
        val outDataLine =
          OutDataLine(
            sequenceMetadata =
              OutDataLine.SequenceMetadata(
                timestamp = Clock.System.now(),
                sequenceNumBackend = 1,
              ),
            clazz = "com.example.DebugClass",
            logLevel = LogLevel.DEBUG,
            message = "debug_message",
            values = emptyList(),
            pid = 12345L,
          )

        // WHEN
        val result = ConsoleOutUtils.formatMessageAsJson(outDataLine)

        // THEN
        result shouldStartWith ANSIColors.GRAY
        result shouldEndWith ANSIColors.RESET
        result shouldContain "\"level\":\"debug\""
      }
    }
  })
