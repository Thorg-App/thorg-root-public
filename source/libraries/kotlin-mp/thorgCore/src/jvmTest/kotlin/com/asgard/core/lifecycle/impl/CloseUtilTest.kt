package com.asgard.core.lifecycle.impl

import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import io.kotest.matchers.shouldBe

class CloseUtilTest :
  AsgardDescribeSpec(
    {
      describe("CloseUtil") {
        describe("executeLogIfErrorDontThrow") {
          val closeUtil = CloseUtil(outFactory, CloseUtil::class)

          it("should execute block") {
            // given
            var blockExecuted = false

            // when
            closeUtil.executeLogIfErrorDontThrow {
              blockExecuted = true
            }

            // then
            blockExecuted shouldBe true
          }

          it("if exception thrown should log an error") {
            clearOutLines()

            closeUtil.executeLogIfErrorDontThrow {
              throw Exception("test-exception-1")
            }

            anyOutLinesAtOrAbove(LogLevel.ERROR) shouldBe true

            getOutLines()
              .filter {
                it.toJson().contains("test-exception-1")
              }.size shouldBe 1

            clearOutLines()
          }
        }

        describe("closeIfErrorLogDontThrow") {
          val closeUtil = CloseUtil(outFactory, CloseUtil::class)

          it("should close AsgardCloseable") {
            // given
            val asgardCloseable =
              object : AsgardCloseable {
                var closed = false

                override suspend fun close() {
                  closed = true
                }
              }

            // when
            closeUtil.closeIfErrorLogDontThrow(asgardCloseable)

            // then
            asgardCloseable.closed shouldBe true
          }

          it("if exception thrown should log an error") {
            clearOutLines()

            val asgardCloseable =
              object : AsgardCloseable {
                override suspend fun close(): Unit = throw Exception("test-exception-2")
              }

            closeUtil.closeIfErrorLogDontThrow(asgardCloseable)

            anyOutLinesAtOrAbove(LogLevel.ERROR) shouldBe true

            getOutLines()
              .filter {
                it.toJson().contains("test-exception-2")
              }.size shouldBe 1

            clearOutLines()
          }
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        // Override the new default to ensure logs are cleared after each test
        autoClearOutLinesAfterTest = true,
      ),
  )
