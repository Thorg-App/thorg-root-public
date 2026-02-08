package com.asgard.core.out

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe

class LogLevelTest :
  DescribeSpec({

    describe("shouldWeLog") {
      it("false when log level WARN asking INFO") {
        val logLevel = LogLevel.WARN
        val otherLogLevel = LogLevel.INFO

        logLevel.shouldWeLog(otherLogLevel) shouldBe false
      }

      it("true when log level INFO asking WARN") {
        val logLevel = LogLevel.INFO
        val otherLogLevel = LogLevel.WARN

        logLevel.shouldWeLog(otherLogLevel) shouldBe true
      }
    }

    describe("MOST_INCLUSIVE_LOG_LEVEL_VALUE is actually most inclusive") {
      it("check that log level value of most inclusive is lowest among all") {

        LogLevel.entries.forEach {
          it.logLevelNumValue shouldBeGreaterThanOrEqual LogLevel.MOST_INCLUSIVE_LOG_LEVEL_VALUE.logLevelNumValue
        }
      }
    }
  })
