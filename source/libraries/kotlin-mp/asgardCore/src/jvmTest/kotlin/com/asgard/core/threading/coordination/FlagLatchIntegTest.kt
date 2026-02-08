package com.asgard.core.threading.coordination

import com.asgard.core.threading.atomic.AsgardAtomicLong
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.asgard.testTools.threading.AsgardHammer
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalKotest::class)
class FlagLatchIntegTest :
  AsgardDescribeSpec({

    describe("FlagLatch concurrent operations").config(isIntegTestEnabled()) {

      it("should block coroutines when flag is false and release when set to true") {
        // GIVEN: FlagLatch initialized to false
        val latch = FlagLatch(initialState = false)
        val counter = AsgardAtomicLong(0L)

        // Create arrays to track coroutine lifecycle
        val startedFlags = Array(10) { CompletableDeferred<Unit>() }
        val completedFlags = Array(10) { CompletableDeferred<Unit>() }

        // WHEN: Launch 10 coroutines that wait for true
        repeat(10) { index ->
          launch(Dispatchers.Default) {
            startedFlags[index].complete(Unit)
            latch.awaitForTrue()
            counter.incrementAndGet()
            completedFlags[index].complete(Unit)
          }
        }

        // Wait for all coroutines to start
        startedFlags.forEach { it.await() }
        delay(1)

        // THEN: All coroutines should be blocked, counter still at 0
        latch.getValue() shouldBe false
        counter.get() shouldBe 0L

        // WHEN: Set flag to true
        latch.setValue(true)

        // THEN: All coroutines should complete
        completedFlags.forEach { it.await() }
        counter.get() shouldBe 10L
        latch.getValue() shouldBe true
      }

      it("should allow immediate continuation when flag is already true") {
        // GIVEN: FlagLatch initialized to true
        val latch = FlagLatch(initialState = true)
        val counter = AsgardAtomicLong(0L)
        val completedFlags = Array(5) { CompletableDeferred<Unit>() }

        // WHEN: Launch coroutines that wait for true
        repeat(5) { index ->
          launch(Dispatchers.Default) {
            latch.awaitForTrue()
            counter.incrementAndGet()
            completedFlags[index].complete(Unit)
          }
        }

        // THEN: All coroutines should complete immediately
        completedFlags.forEach { it.await() }
        counter.get() shouldBe 5L
        latch.getValue() shouldBe true
      }

      it("should handle toggling flag from true to false and back") {
        // GIVEN: FlagLatch initialized to true
        val latch = FlagLatch(initialState = true)
        val firstBatchCounter = AsgardAtomicLong(0L)
        val secondBatchCounter = AsgardAtomicLong(0L)

        // WHEN: First batch waits (flag is true, should pass immediately)
        val firstBatchFlags = Array(3) { CompletableDeferred<Unit>() }
        repeat(3) { index ->
          launch(Dispatchers.Default) {
            latch.awaitForTrue()
            firstBatchCounter.incrementAndGet()
            firstBatchFlags[index].complete(Unit)
          }
        }

        // THEN: First batch completes
        firstBatchFlags.forEach { it.await() }
        firstBatchCounter.get() shouldBe 3L

        // WHEN: Set flag to false
        latch.setValue(false)
        latch.getValue() shouldBe false

        // Launch second batch that should be blocked
        val secondBatchStartedFlags = Array(5) { CompletableDeferred<Unit>() }
        val secondBatchCompletedFlags = Array(5) { CompletableDeferred<Unit>() }
        repeat(5) { index ->
          launch(Dispatchers.Default) {
            secondBatchStartedFlags[index].complete(Unit)
            latch.awaitForTrue()
            secondBatchCounter.incrementAndGet()
            secondBatchCompletedFlags[index].complete(Unit)
          }
        }

        // Wait for second batch to start
        secondBatchStartedFlags.forEach { it.await() }
        delay(1)

        // THEN: Second batch should be blocked
        secondBatchCounter.get() shouldBe 0L
        firstBatchCounter.get() shouldBe 3L

        // WHEN: Set flag back to true
        latch.setValue(true)

        // THEN: Second batch completes
        secondBatchCompletedFlags.forEach { it.await() }
        secondBatchCounter.get() shouldBe 5L
        latch.getValue() shouldBe true
      }

      it("should handle multiple concurrent awaiters") {
        // GIVEN: FlagLatch initialized to false
        val latch = FlagLatch(initialState = false)
        val completionCounter = AsgardAtomicLong(0L)
        val hammer = AsgardHammer.standard()

        // WHEN: Multiple coroutines wait on the same latch
        launch(Dispatchers.Default) {
          hammer.executeInParallelOnce(howMany = 50) {
            latch.awaitForTrue()
            completionCounter.incrementAndGet()
          }
        }

        // Give coroutines time to start waiting
        Thread.sleep(100)

        // THEN: None should have completed yet
        completionCounter.get() shouldBe 0L
        latch.getValue() shouldBe false

        // WHEN: Set flag to true
        latch.setValue(true)

        // Give time for all coroutines to complete
        Thread.sleep(100)

        // THEN: All 50 coroutines should have completed
        completionCounter.get() shouldBe 50L
        latch.getValue() shouldBe true
      }

      it("should handle rapid toggling of flag state") {
        // GIVEN: FlagLatch initialized to false
        val latch = FlagLatch(initialState = false)
        val counter = AsgardAtomicLong(0L)

        // WHEN: Toggle flag multiple times
        latch.setValue(true)
        latch.getValue() shouldBe true

        latch.setValue(false)
        latch.getValue() shouldBe false

        latch.setValue(true)
        latch.getValue() shouldBe true

        latch.setValue(false)
        latch.getValue() shouldBe false

        // Launch coroutines to wait
        val completedFlags = Array(7) { CompletableDeferred<Unit>() }
        repeat(7) { index ->
          launch(Dispatchers.Default) {
            latch.awaitForTrue()
            counter.incrementAndGet()
            completedFlags[index].complete(Unit)
          }
        }

        delay(1)

        // THEN: Coroutines should be blocked
        counter.get() shouldBe 0L

        // WHEN: Set to true
        latch.setValue(true)

        // THEN: All complete
        completedFlags.forEach { it.await() }
        counter.get() shouldBe 7L
      }

      it("should handle setting flag to same value multiple times") {
        // GIVEN: FlagLatch initialized to false
        val latch = FlagLatch(initialState = false)

        // WHEN: Set to false multiple times (same as initial)
        latch.setValue(false)
        latch.setValue(false)
        latch.setValue(false)

        // THEN: Should remain false
        latch.getValue() shouldBe false

        // WHEN: Set to true multiple times
        latch.setValue(true)
        latch.setValue(true)
        latch.setValue(true)

        // THEN: Should remain true
        latch.getValue() shouldBe true

        // Verify awaiting still works
        val completedFlag = CompletableDeferred<Unit>()
        launch(Dispatchers.Default) {
          latch.awaitForTrue()
          completedFlag.complete(Unit)
        }

        completedFlag.await()
        latch.getValue() shouldBe true
      }

      it("should properly reset when transitioning from true to false to true again") {
        // GIVEN: FlagLatch initialized to true
        val latch = FlagLatch(initialState = true)
        val firstBatchCounter = AsgardAtomicLong(0L)
        val secondBatchCounter = AsgardAtomicLong(0L)

        // WHEN: First batch awaits (should complete immediately)
        val firstBatchFlag = CompletableDeferred<Unit>()
        launch(Dispatchers.Default) {
          latch.awaitForTrue()
          firstBatchCounter.incrementAndGet()
          firstBatchFlag.complete(Unit)
        }

        firstBatchFlag.await()
        firstBatchCounter.get() shouldBe 1L

        // WHEN: Set to false
        latch.setValue(false)
        latch.getValue() shouldBe false

        // Launch second batch (should be blocked)
        val secondBatchFlags = Array(5) { CompletableDeferred<Unit>() }
        repeat(5) { index ->
          launch(Dispatchers.Default) {
            latch.awaitForTrue()
            secondBatchCounter.incrementAndGet()
            secondBatchFlags[index].complete(Unit)
          }
        }

        delay(1)
        secondBatchCounter.get() shouldBe 0L

        // WHEN: Set back to true (should create new deferred and release)
        latch.setValue(true)

        // THEN: Second batch completes independently
        secondBatchFlags.forEach { it.await() }
        secondBatchCounter.get() shouldBe 5L
        firstBatchCounter.get() shouldBe 1L
        latch.getValue() shouldBe true
      }

      it("should handle concurrent getValue and setValue operations") {
        // GIVEN: FlagLatch initialized to false
        val latch = FlagLatch(initialState = false)
        val hammer = AsgardHammer.standard()
        val awaitCompletionCounter = AsgardAtomicLong(0L)

        // WHEN: Concurrent setValue operations (all setting to true)
        launch(Dispatchers.Default) {
          hammer.executeInParallelOnce(howMany = 25) {
            latch.setValue(true)
          }
        }

        // Concurrent getValue operations
        launch(Dispatchers.Default) {
          hammer.executeInParallelOnce(howMany = 25) {
            latch.getValue()
          }
        }

        // Wait for operations to complete
        Thread.sleep(100)

        // THEN: Flag should be true
        latch.getValue() shouldBe true

        // Launch awaiters (should complete immediately)
        launch(Dispatchers.Default) {
          hammer.executeInParallelOnce(howMany = 20) {
            latch.awaitForTrue()
            awaitCompletionCounter.incrementAndGet()
          }
        }

        Thread.sleep(100)
        awaitCompletionCounter.get() shouldBe 20L
      }

      it("should handle mixed concurrent operations with blocking and non-blocking awaits") {
        // GIVEN: FlagLatch initialized to false
        val latch = FlagLatch(initialState = false)
        val blockedCounter = AsgardAtomicLong(0L)
        val nonBlockedCounter = AsgardAtomicLong(0L)

        // WHEN: Launch first batch that will be blocked
        val firstBatchFlags = Array(10) { CompletableDeferred<Unit>() }
        repeat(10) { index ->
          launch(Dispatchers.Default) {
            latch.awaitForTrue()
            blockedCounter.incrementAndGet()
            firstBatchFlags[index].complete(Unit)
          }
        }

        delay(1)

        // THEN: First batch is blocked
        blockedCounter.get() shouldBe 0L

        // WHEN: Set to true
        latch.setValue(true)

        // Wait for first batch to complete
        firstBatchFlags.forEach { it.await() }
        blockedCounter.get() shouldBe 10L

        // WHEN: Launch second batch (should not be blocked)
        val secondBatchFlags = Array(15) { CompletableDeferred<Unit>() }
        repeat(15) { index ->
          launch(Dispatchers.Default) {
            latch.awaitForTrue()
            nonBlockedCounter.incrementAndGet()
            secondBatchFlags[index].complete(Unit)
          }
        }

        // THEN: Second batch completes immediately
        secondBatchFlags.forEach { it.await() }
        nonBlockedCounter.get() shouldBe 15L
        blockedCounter.get() shouldBe 10L
      }
    }
  })
