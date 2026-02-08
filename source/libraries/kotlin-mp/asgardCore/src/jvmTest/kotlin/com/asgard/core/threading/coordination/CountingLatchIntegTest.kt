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
class CountingLatchIntegTest :
  AsgardDescribeSpec({

    describe("CountingLatch concurrent operations").config(isIntegTestEnabled()) {

      it("should properly block coroutines until latch reaches zero") {
        // GIVEN: Create latch with initial count of 5
        val latch = CountingLatch(counter = 5)
        val counter = AsgardAtomicLong(0L)

        // Create arrays to track coroutine lifecycle
        val startedFlags = Array(10) { CompletableDeferred<Unit>() }
        val completedFlags = Array(10) { CompletableDeferred<Unit>() }

        // WHEN: Launch 10 coroutines that wait on the latch
        repeat(10) { index ->
          launch(Dispatchers.Default) {
            startedFlags[index].complete(Unit)
            latch.awaitZeroedOut()
            counter.incrementAndGet()
            completedFlags[index].complete(Unit)
          }
        }

        // Wait for all coroutines to start
        startedFlags.forEach { it.await() }

        // THEN: Counter should still be zero after counting down 4 times
        latch.decrement()
        latch.decrement()
        latch.decrement()
        latch.decrement()
        delay(1)

        latch.getPendingCount() shouldBe 1L
        counter.get() shouldBe 0L

        // WHEN: Count down once more to reach zero
        latch.decrement()

        // THEN: All coroutines should complete
        completedFlags.forEach { it.await() }
        counter.get() shouldBe 10L
        latch.getPendingCount() shouldBe 0L
        latch.isZeroedOut() shouldBe true

        // WHEN: Verify latch is reusable - increment it again and launch new batch of coroutines
        val secondBatchStartedFlags = Array(7) { CompletableDeferred<Unit>() }
        val secondBatchCompletedFlags = Array(7) { CompletableDeferred<Unit>() }

        latch.increment()
        latch.increment()
        latch.increment()

        repeat(7) { index ->
          launch(Dispatchers.Default) {
            secondBatchStartedFlags[index].complete(Unit)
            latch.awaitZeroedOut()
            counter.incrementAndGet()
            secondBatchCompletedFlags[index].complete(Unit)
          }
        }

        // Wait for second batch to start
        secondBatchStartedFlags.forEach { it.await() }
        delay(1)

        // THEN: Second batch should be blocked, counter still at 10
        latch.getPendingCount() shouldBe 3L
        counter.get() shouldBe 10L

        // WHEN: Decrement twice (still 1 remaining)
        latch.decrement()
        latch.decrement()

        // THEN: Still blocked
        latch.getPendingCount() shouldBe 1L
        counter.get() shouldBe 10L

        // WHEN: Final decrement to release second batch
        latch.decrement()

        // THEN: Second batch completes, counter is now 17
        secondBatchCompletedFlags.forEach { it.await() }
        counter.get() shouldBe 17L
        latch.getPendingCount() shouldBe 0L
        latch.isZeroedOut() shouldBe true
      }

      it("should handle concurrent increments and decrements correctly") {
        // GIVEN: Latch starting at zero
        val latch = CountingLatch(counter = 0L)
        val hammer = AsgardHammer.standard()

        // WHEN: Hammer with concurrent increments
        hammer.executeInParallelOnce(howMany = 100) {
          latch.increment()
        }

        // THEN: Counter should be 100
        latch.getPendingCount() shouldBe 100L
        latch.isNotZeroedOut() shouldBe true

        // WHEN: Hammer with concurrent decrements
        hammer.executeInParallelOnce(howMany = 100) {
          latch.decrement()
        }

        // THEN: Counter should be back to zero
        latch.awaitZeroedOut()
        latch.getPendingCount() shouldBe 0L
        latch.isZeroedOut() shouldBe true
      }

      it("should handle concurrent awaiters correctly") {
        // GIVEN: Latch with count of 1
        val latch = CountingLatch(counter = 1L)
        val completionCounter = AsgardAtomicLong(0L)
        val hammer = AsgardHammer.standard()

        // WHEN: Multiple coroutines wait on the same latch
        launch(Dispatchers.Default) {
          hammer.executeInParallelOnce(howMany = 50) {
            latch.awaitZeroedOut()
            completionCounter.incrementAndGet()
          }
        }

        // Give coroutines time to start waiting
        Thread.sleep(100)

        // THEN: None should have completed yet
        completionCounter.get() shouldBe 0L

        // WHEN: Decrement the latch to zero
        latch.decrement()

        // Wait for all awaiters to complete
        latch.awaitZeroedOut()

        // Give time for counter increments to complete
        Thread.sleep(100)

        // THEN: All 50 coroutines should have completed
        completionCounter.get() shouldBe 50L
      }

      it("should handle setCount to increase count") {
        // GIVEN: Latch at zero
        val latch = CountingLatch(counter = 0L)
        val counter = AsgardAtomicLong(0L)
        val completedFlags = Array(5) { CompletableDeferred<Unit>() }

        // WHEN: Set count to 3
        latch.setCount(3)

        // Launch coroutines waiting on latch
        repeat(5) { index ->
          launch(Dispatchers.Default) {
            latch.awaitZeroedOut()
            counter.incrementAndGet()
            completedFlags[index].complete(Unit)
          }
        }

        // THEN: Count should be 3 and counter still zero
        latch.getPendingCount() shouldBe 3L
        counter.get() shouldBe 0L

        // WHEN: Decrement to zero
        latch.decrement(decrementAmount = 3L)

        // THEN: All coroutines complete
        completedFlags.forEach { it.await() }
        counter.get() shouldBe 5L
        latch.isZeroedOut() shouldBe true
      }

      it("should handle setCount to decrease count") {
        // GIVEN: Latch with count of 10
        val latch = CountingLatch(counter = 10L)
        val counter = AsgardAtomicLong(0L)
        val completedFlags = Array(3) { CompletableDeferred<Unit>() }

        // Launch coroutines waiting on latch
        repeat(3) { index ->
          launch(Dispatchers.Default) {
            latch.awaitZeroedOut()
            counter.incrementAndGet()
            completedFlags[index].complete(Unit)
          }
        }

        // WHEN: Set count down to 2
        latch.setCount(2)

        // THEN: Count should be 2 and coroutines still waiting
        latch.getPendingCount() shouldBe 2L
        counter.get() shouldBe 0L

        // WHEN: Set count to zero
        latch.setCount(0)

        // THEN: All coroutines complete
        completedFlags.forEach { it.await() }
        counter.get() shouldBe 3L
        latch.isZeroedOut() shouldBe true
      }

      it("should properly reset when transitioning from zero to non-zero") {
        // GIVEN: Latch at zero
        val latch = CountingLatch(counter = 0L)
        val firstBatchCounter = AsgardAtomicLong(0L)
        val secondBatchCounter = AsgardAtomicLong(0L)

        // WHEN: First batch - increment and then decrement
        latch.increment()

        val firstBatchFlag = CompletableDeferred<Unit>()
        launch(Dispatchers.Default) {
          latch.awaitZeroedOut()
          firstBatchCounter.incrementAndGet()
          firstBatchFlag.complete(Unit)
        }

        latch.decrement()
        latch.awaitZeroedOut()
        firstBatchFlag.await()

        // THEN: First batch completes
        firstBatchCounter.get() shouldBe 1L

        // WHEN: Second batch - increment again (should create new deferred)
        latch.increment()

        val secondBatchFlags = Array(5) { CompletableDeferred<Unit>() }
        repeat(5) { index ->
          launch(Dispatchers.Default) {
            latch.awaitZeroedOut()
            secondBatchCounter.incrementAndGet()
            secondBatchFlags[index].complete(Unit)
          }
        }

        latch.decrement()

        // THEN: Second batch completes independently
        secondBatchFlags.forEach { it.await() }
        secondBatchCounter.get() shouldBe 5L
        firstBatchCounter.get() shouldBe 1L
      }

      it("should handle mixed concurrent operations with AsgardHammer") {
        // GIVEN: Latch starting at 100
        val latch = CountingLatch(counter = 100L)
        val hammer = AsgardHammer.standard()
        val awaitCompletionCounter = AsgardAtomicLong(0L)

        // WHEN: Concurrent increments and decrements
        launch(Dispatchers.Default) {
          hammer.executeInParallelOnce(howMany = 50) {
            latch.increment()
          }
        }

        launch(Dispatchers.Default) {
          hammer.executeInParallelOnce(howMany = 50) {
            latch.decrement()
          }
        }

        // Wait for operations to settle
        Thread.sleep(100)

        // Should still be at 100 (50 increments, 50 decrements)
        latch.getPendingCount() shouldBe 100L

        // Launch awaiters
        launch(Dispatchers.Default) {
          hammer.executeInParallelOnce(howMany = 20) {
            latch.awaitZeroedOut()
            awaitCompletionCounter.incrementAndGet()
          }
        }

        // WHEN: Decrement to zero
        latch.decrement(decrementAmount = 100L)

        // THEN: All awaiters complete
        latch.awaitZeroedOut()
        Thread.sleep(100)
        awaitCompletionCounter.get() shouldBe 20L
      }
    }
  })
