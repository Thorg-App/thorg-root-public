package com.asgard.core.util

import com.asgard.core.util.time.Stopwatch
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalKotest::class)
@ExperimentalTime
class StopwatchIntegTest :
  AsgardDescribeSpec({
    describe("Stopwatch functionality").config(enabledIf = { isIntegTestEnabled() }) {

      it("GIVEN a new stopwatch WHEN started THEN isRunning should be true") {
        withClue("GIVEN a new stopwatch") {
          val stopwatch = Stopwatch()
          withClue("WHEN started") {
            stopwatch.start()
          }
          withClue("THEN isRunning should be true") {
            stopwatch.isRunning shouldBe true
          }
          stopwatch.stop()
        }
      }

      it("GIVEN a running stopwatch WHEN stopped THEN isRunning should be false") {
        withClue("GIVEN a running stopwatch") {
          val stopwatch = Stopwatch()
          stopwatch.start()
          withClue("WHEN stopped") {
            stopwatch.stop()
          }
          withClue("THEN isRunning should be false") {
            stopwatch.isRunning shouldBe false
          }
        }
      }

      it("GIVEN a stopwatch WHEN measuring elapsed time THEN elapsed time should be within expected range") {
        withClue("GIVEN a stopwatch") {
          val stopwatch = Stopwatch()
          withClue("WHEN measuring elapsed time by sleeping for 10ms") {
            val startSystemTime = system().currentTimeMillis()
            stopwatch.start()
            Thread.sleep(10)
            stopwatch.stop()
            val endSystemTime = system().currentTimeMillis()
            val systemElapsed = (endSystemTime - startSystemTime).milliseconds

            val elapsed = stopwatch.elapsed()
            // Windows has ~15ms timer resolution, so use wider tolerance (2x)
            val tolerance = 30.milliseconds
            val lowerBound = if (systemElapsed > tolerance) systemElapsed - tolerance else 1.milliseconds
            val upperBound = systemElapsed + tolerance

            withClue(
              "THEN elapsed time should be close to system elapsed time " +
                "(stopwatch: $elapsed, system: $systemElapsed, " +
                "lowerBound: $lowerBound, upperBound: $upperBound)",
            ) {
              (elapsed >= lowerBound) shouldBe true
              (elapsed <= upperBound) shouldBe true
            }
          }
        }
      }

      it("GIVEN a stopwatch WHEN reset THEN elapsed time should be zero and not running") {
        withClue("GIVEN a stopwatch with some elapsed time") {
          val stopwatch = Stopwatch()
          stopwatch.start()
          Thread.sleep(10)
          stopwatch.stop()
        }
        withClue("WHEN reset is called") {
          val stopwatch =
            Stopwatch().apply {
              start()
              Thread.sleep(10)
              stop()
              reset()
            }
          withClue("THEN elapsed time should be zero") {
            stopwatch.elapsed() shouldBe Duration.ZERO
          }
          withClue("THEN isRunning should be false") {
            stopwatch.isRunning shouldBe false
          }
        }
      }

      it("GIVEN a stopwatch WHEN started and stopped multiple times THEN elapsed time is cumulative within expected range") {
        withClue("GIVEN a new stopwatch") {
          val stopwatch = Stopwatch()

          withClue("WHEN performing the first cycle with a 10ms sleep") {
            val firstStartTime = system().currentTimeMillis()
            stopwatch.start()
            delay(10)
            stopwatch.stop()
            val firstEndTime = system().currentTimeMillis()
            val firstSystemElapsed = (firstEndTime - firstStartTime).milliseconds

            val firstElapsed = stopwatch.elapsed()
            // Windows has ~15ms timer resolution, so use wider tolerance (2x)
            val tolerance = 30.milliseconds
            val lowerBound =
              if (firstSystemElapsed > tolerance) firstSystemElapsed - tolerance else 1.milliseconds
            val upperBound = firstSystemElapsed + tolerance

            withClue(
              "THEN first cycle should measure close to system time " +
                "(stopwatch: $firstElapsed, system: $firstSystemElapsed, " +
                "lowerBound: $lowerBound, upperBound: $upperBound)",
            ) {
              (firstElapsed >= lowerBound) shouldBe true
              (firstElapsed <= upperBound) shouldBe true
            }
          }

          val firstElapsed = stopwatch.elapsed()

          withClue("WHEN performing a second cycle with another 10ms sleep") {
            val secondStartTime = system().currentTimeMillis()
            stopwatch.start()
            delay(10)
            stopwatch.stop()
            val secondEndTime = system().currentTimeMillis()
            val secondSystemElapsed = (secondEndTime - secondStartTime).milliseconds

            val totalElapsed = stopwatch.elapsed()
            val secondInterval = totalElapsed - firstElapsed

            // Windows has ~15ms timer resolution, so use wider tolerance (2x)
            val tolerance = 30.milliseconds
            val lowerBound =
              if (secondSystemElapsed > tolerance) secondSystemElapsed - tolerance else 1.milliseconds
            val upperBound = secondSystemElapsed + tolerance

            withClue(
              "THEN second cycle should measure close to system time " +
                "(secondInterval: $secondInterval, systemElapsed: $secondSystemElapsed, " +
                "lowerBound: $lowerBound, upperBound: $upperBound)",
            ) {
              (secondInterval >= lowerBound) shouldBe true
              (secondInterval <= upperBound) shouldBe true
            }
          }

          withClue("THEN total elapsed time should be cumulative") {
            val totalElapsed = stopwatch.elapsed()
            (totalElapsed > firstElapsed) shouldBe true
          }
        }
      }
    }
  })
