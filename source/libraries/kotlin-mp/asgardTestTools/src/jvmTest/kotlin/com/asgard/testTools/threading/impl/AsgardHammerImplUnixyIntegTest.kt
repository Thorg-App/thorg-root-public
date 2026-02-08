package com.asgard.testTools.threading.impl

import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.threading.atomic.AsgardAtomicLong
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.asgard.testTools.threading.AsgardHammer
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class AsgardHammerImplUnixyIntegTest :
  AsgardDescribeSpec({

    describe("hammerSimpleToStressTestInParallel").config(
      isIntegTestEnabled(
        // For now, we are running this test only on Unixy OSes as under jenkins on our
        // slow windows build box this test doesn't show the expected race condition.
        // While it quite reliably shows the race condition on faster Unixy boxes.
        SimplifiedOS.Unixy,
      ),
    ) {
      val howManyThreads = 100
      val incrementsPerThread = 1000
      val expectedTotal = howManyThreads * incrementsPerThread

      describe("GIVEN a computer with more than 1 core") {
        withClue("There should be more than 1 available processor for this test to be valid") {
          Runtime.getRuntime().availableProcessors() shouldBeGreaterThan 1
        }

        describe("GIVEN standard AsgardHammer") {

          val out = outFactory.getOutForClass(AsgardHammerImplUnixyIntegTest::class)

          describe("WHEN used with counting up") {
            var count = 0
            val atomicCount = AsgardAtomicLong(0)
            AsgardHammer.standard().executeInParallel(
              howManyThreads,
              // Each thread performs multiple increments to maximize race condition opportunities
              iterationsPerCoroutine = incrementsPerThread,
            ) {
              count++
              atomicCount.getAndIncrement()
            }

            it("THEN non-atomic count is less than expected total due to") {
              out.info("Count was $count (expected: $expectedTotal)")
              println("Count was $count (expected: $expectedTotal)")

              count shouldBeLessThan expectedTotal
            }

            it("AND atomic count matches expected total") {
              atomicCount.get() shouldBe expectedTotal
            }
          }
        }
      }
    }
  })
