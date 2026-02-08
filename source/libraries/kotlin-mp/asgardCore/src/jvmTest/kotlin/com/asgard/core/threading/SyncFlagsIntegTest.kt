package com.asgard.core.threading

import com.asgard.core.exception.surface.AsgardIllegalStateException
import com.asgard.core.exception.surface.AsgardTimeoutException
import com.asgard.core.out.LogLevel
import com.asgard.core.out.impl.NoOpOutFactory
import com.asgard.core.threading.coordination.SyncFlags
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.*
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val DELAY_MILLIS_DEEMED_LONG_ENOUGH_FOR_JOB_LAUNCH: Long = 20

val config =
  AsgardDescribeSpecConfig(
    afterTestLogLevelVerifyConfig = VerifyNoLinesAtOrAbove(LogLevel.DATA_ERROR),
    autoClearOutLinesAfterTest = true,
  )

@OptIn(ExperimentalKotest::class)
class SyncFlagsIntegTest :
  AsgardDescribeSpec(
    {
      describe("SyncFlags tests with no-op Out").config(isIntegTestEnabled()) {
        lateinit var syncFlags: SyncFlags
        val outFactory = NoOpOutFactory()

        beforeEach {
          // Create a fresh instance for each test to avoid state leakage.
          syncFlags = SyncFlags(outFactory)
        }

        describe("registerIncompleteFlag") {
          it("should register a new incomplete flag") {
            // No concurrency or time simulation needed, just call suspend methods directly.
            syncFlags.registerIncompleteFlag("testFlag")
            syncFlags.isFlagComplete("testFlag") shouldBe false
          }

          it("should reset a completed flag to incomplete when re-registered") {
            syncFlags.registerIncompleteFlag("testFlag")
            syncFlags.completeFlag("testFlag")
            syncFlags.isFlagComplete("testFlag") shouldBe true

            // Re-register the same flag
            syncFlags.registerIncompleteFlag("testFlag")
            syncFlags.isFlagComplete("testFlag") shouldBe false
          }

          it("should not switch out incomplete flag with a new one as someone could be waiting for it") {
            syncFlags.registerIncompleteFlag("testFlag")

            val job =
              launch {
                syncFlags.waitForFlags(listOf("testFlag"))
              }
            // Add delay for job to start waiting on the flag before we make changes
            // to the flag.
            delay(DELAY_MILLIS_DEEMED_LONG_ENOUGH_FOR_JOB_LAUNCH)

            // Now the same flag is put back, if we don't check that the flag
            // is already there the job will never complete.
            syncFlags.registerIncompleteFlag("testFlag")

            // Since when we resolve the flag, if we swapped them out we would be resolving
            // the new flag and not the old one that the job is waiting for.
            syncFlags.completeFlag("testFlag")

            withTimeout(300.milliseconds) {
              job.join()
            }
          }
        }

        describe("completeFlag") {
          it("should complete a registered flag") {
            syncFlags.registerIncompleteFlag("flagA")
            syncFlags.isFlagComplete("flagA") shouldBe false

            syncFlags.completeFlag("flagA")
            syncFlags.isFlagComplete("flagA") shouldBe true
          }

          it("should throw if trying to complete a non-registered flag") {
            val exc =
              shouldThrow<AsgardIllegalStateException> {
                syncFlags.completeFlag("nonExistent")
              }

            exc.message shouldBe "Flag name is not registered."
            exc.values.any { it.value == "nonExistent" } shouldBe true
          }

          it("should be a no-op if completing already completed flag") {
            syncFlags.registerIncompleteFlag("flagA")
            syncFlags.completeFlag("flagA")
            syncFlags.isFlagComplete("flagA") shouldBe true

            syncFlags.completeFlag("flagA")
            syncFlags.isFlagComplete("flagA") shouldBe true
          }
        }

        describe("waitForFlags") {
          it("should return immediately if the flags are already complete") {
            syncFlags.registerIncompleteFlag("flagA")
            syncFlags.registerIncompleteFlag("flagB")
            syncFlags.completeFlag("flagA")
            syncFlags.completeFlag("flagB")

            withTimeout(100.milliseconds) {
              syncFlags.waitForFlags(listOf("flagA", "flagB"))
            }
          }

          it("should suspend until the flags are completed") {
            // Here we use concurrency (launch, delay), so let's keep runTest for deterministic behavior.
            syncFlags.registerIncompleteFlag("flagA")
            syncFlags.registerIncompleteFlag("flagB")

            val job =
              launch {
                // This should suspend until we complete both flags.
                syncFlags.waitForFlags(listOf("flagA", "flagB"))
              }

            delay(DELAY_MILLIS_DEEMED_LONG_ENOUGH_FOR_JOB_LAUNCH)
            job.isActive shouldBe true

            syncFlags.completeFlag("flagA")
            delay(DELAY_MILLIS_DEEMED_LONG_ENOUGH_FOR_JOB_LAUNCH)
            job.isActive shouldBe true

            syncFlags.completeFlag("flagB")
            delay(DELAY_MILLIS_DEEMED_LONG_ENOUGH_FOR_JOB_LAUNCH)
            job.isActive shouldBe false
          }

          it("should throw if any requested flag is not registered") {
            // Just a synchronous check with a suspend function, no need for runTest.
            syncFlags.registerIncompleteFlag("flagA")

            val exc =
              shouldThrow<AsgardIllegalStateException> {
                syncFlags.waitForFlags(listOf("flagA", "flagB"))
              }

            exc.message shouldBe "Flag name is not registered."
            exc.values.any { it.value == "flagB" } shouldBe true
          }
        }

        describe("isFlagComplete") {
          it("returns false if flag not registered") {
            // Simple suspend call, no concurrency or virtual time needed.
            syncFlags.isFlagComplete("unknownFlag") shouldBe false
          }

          it("returns true if the flag is completed") {
            syncFlags.registerIncompleteFlag("doneFlag")
            syncFlags.completeFlag("doneFlag")
            syncFlags.isFlagComplete("doneFlag") shouldBe true
          }

          it("returns false if the flag is registered but not completed") {
            syncFlags.registerIncompleteFlag("pendingFlag")
            syncFlags.isFlagComplete("pendingFlag") shouldBe false
          }
        }

        describe("concurrency tests") {
          it("Be able to complete a flag on separate co-routine.") {
            syncFlags.registerIncompleteFlag("flagX")
            val waiter =
              async {
                syncFlags.waitForFlags(listOf("flagX"))
                "waiter_done"
              }

            delay(DELAY_MILLIS_DEEMED_LONG_ENOUGH_FOR_JOB_LAUNCH)
            waiter.isActive shouldBe true

            val completer =
              async {
                delay(DELAY_MILLIS_DEEMED_LONG_ENOUGH_FOR_JOB_LAUNCH)
                syncFlags.completeFlag("flagX")
                "completer_done"
              }

            val results = awaitAll(waiter, completer)
            results.sorted() shouldBe listOf("completer_done", "waiter_done")
          }

          it("re-registering a completed flag while waiting should not unblock until completed again") {
            val flagName = "flagY"

            syncFlags.registerIncompleteFlag(flagName)
            syncFlags.completeFlag(flagName)
            syncFlags.isFlagComplete(flagName) shouldBe true

            syncFlags.registerIncompleteFlag(flagName)
            syncFlags.isFlagComplete(flagName) shouldBe false

            val waiter =
              async {
                syncFlags.waitForFlags(listOf(flagName))
                "done"
              }

            delay(DELAY_MILLIS_DEEMED_LONG_ENOUGH_FOR_JOB_LAUNCH.milliseconds)
            waiter.isActive shouldBe true

            syncFlags.completeFlag(flagName)
            waiter.await() shouldBe "done"
          }
        }
      }

      describe("SyncFlags with SpyOut").config(isIntegTestEnabled()) {
        val out = outFactory.getOutForClass(SyncFlagsIntegTest::class)

        lateinit var syncFlags: SyncFlags

        beforeEach {
          syncFlags = SyncFlags(outFactory)

          clearOutLines()
        }

        describe("waitForFlagsWithTimeout").config(isIntegTestEnabled()) {
          it("should return immediately if flags are already complete") {
            syncFlags.registerIncompleteFlag("flagA")
            syncFlags.registerIncompleteFlag("flagB")

            syncFlags.completeFlag("flagA")
            syncFlags.completeFlag("flagB")

            // Should return immediately
            syncFlags.waitForFlagsWithTimeout(
              listOf("flagA", "flagB"),
              totalTimeout = 5.seconds,
              loggingInterval = 1.seconds,
            )

            // No logs expected since no waiting was needed
            getOutLines().filter { it.message != SyncFlags.Messages.REQUESTED_FLAGS_COMPLETED }.size shouldBe 0
          }

          it("should wait and then succeed before timeout") {
            syncFlags.registerIncompleteFlag("flagA")

            val job =
              launch {
                // Complete the flag after some delay
                delay(100.milliseconds)
                syncFlags.completeFlag("flagA")
              }

            syncFlags.waitForFlagsWithTimeout(
              listOf("flagA"),
              totalTimeout = 300.milliseconds,
              loggingInterval = 50.milliseconds,
            )

            // Wait for completion.
            job.join()

            // We expect at least one logging interval to pass before completion
            // The first interval (1s) will trigger a log since flag is not complete at 1s
            getOutLines().size shouldBeGreaterThanOrEqual 1
            getOutLines().first().message shouldBe SyncFlags.Messages.WAITING_FOR_FLAGS
          }

          it("should throw if totalTimeout expires") {
            syncFlags.registerIncompleteFlag("flagX")
            // Never complete flagX

            val exception =
              shouldThrow<AsgardTimeoutException> {
                syncFlags.waitForFlagsWithTimeout(
                  listOf("flagX"),
                  totalTimeout = 100.milliseconds,
                  loggingInterval = 20.milliseconds,
                )
              }

            // Check that logs were printed at intervals before timeout
            // With 2s total and logging every 0.5s, we expect multiple logs
            getOutLines().isNotEmpty() shouldBe true
            exception.message?.contains(SyncFlags.Messages.TIMEOUT_WAITING_FOR_FLAGS) shouldBe true
          }

          it("should throw if a flag is not registered") {
            syncFlags.registerIncompleteFlag("flagA")
            // flagB not registered

            shouldThrow<AsgardIllegalStateException> {
              syncFlags.waitForFlagsWithTimeout(
                listOf("flagA", "flagB"),
                totalTimeout = 500.milliseconds,
                loggingInterval = 100.milliseconds,
              )
            }.message?.contains("Flag name") shouldBe true
          }

          it("should log multiple times if flags take long to complete") {
            syncFlags.registerIncompleteFlag("flagA")
            syncFlags.registerIncompleteFlag("flagB")

            val jobThatCompletesFlags =
              launch {
                delay(300.milliseconds)
                syncFlags.completeFlag("flagA")
                syncFlags.completeFlag("flagB")
              }

            syncFlags.waitForFlagsWithTimeout(
              listOf("flagA", "flagB"),
              totalTimeout = 1.seconds,
              loggingInterval = 50.milliseconds,
            )

            jobThatCompletesFlags.join()

            getOutLines()
              .filter {
                it.message == SyncFlags.Messages.WAITING_FOR_FLAGS
              }.size
              .shouldBeGreaterThanOrEqual(2)
          }
        }
      }
    },
    config = config,
  )
