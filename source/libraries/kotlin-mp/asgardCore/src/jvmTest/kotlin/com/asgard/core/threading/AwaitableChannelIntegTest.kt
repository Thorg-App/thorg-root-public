package com.asgard.core.threading

import com.asgard.core.threading.channels.AwaitableChannel
import com.asgard.core.threading.coordination.CountDownLatch
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

val TINY_DELAY_POST_COUNT_DOWN_OF_LATCH = 2L

@OptIn(ExperimentalKotest::class)
class AwaitableChannelIntegTest :
  AsgardDescribeSpec({

    describe("AwaitableChannel awaiting functionality").config(enabledIf = { isIntegTestEnabled() }) {

      it("should await completion of single event processing") {
        // Given
        val channel = AwaitableChannel<String>(outFactory)
        val processedEvents = ConcurrentLinkedQueue<String>()

        // Start consumer

        val countDownLatch = CountDownLatch(1)

        val launched =
          launch {
            channel.startConsumingEventsBlocking(
              process = { event ->
                countDownLatch.countDown()
                processedEvents.add(event)
              },
              onProcessFailure = { _, _ -> },
            )
          }

        // When
        channel.enqueueEventOntoChannel("test-event")
        channel.getOutstandingEventCount() shouldBe 1

        // Make sure event processing has started
        countDownLatch.await(60.seconds)
        delay(TINY_DELAY_POST_COUNT_DOWN_OF_LATCH)

        channel.await(60.seconds) // This should block until event is processed

        // Then
        processedEvents shouldHaveSize 1
        channel.getOutstandingEventCount() shouldBe 0
        processedEvents.first() shouldBe "test-event"
        launched.cancel()
      }

      it("should await completion of multiple events processing") {
        // Given
        val channel = AwaitableChannel<Int>(outFactory)
        val processedEvents = ConcurrentLinkedQueue<Int>()

        val countDownLatch = CountDownLatch(5) // Wait for all 5 events to start processing

        // Start consumer
        val launched =
          launch {
            channel.startConsumingEventsBlocking(
              process = { event ->
                countDownLatch.countDown()
                processedEvents.add(event)
              },
              onProcessFailure = { _, _ -> },
            )
          }

        // When
        repeat(5) { i ->
          channel.enqueueEventOntoChannel(i)
        }

        // Make sure all events processing has started
        countDownLatch.await(60.seconds)
        delay(TINY_DELAY_POST_COUNT_DOWN_OF_LATCH)

        channel.await(60.seconds) // This should block until all events are processed

        // Then
        processedEvents shouldHaveSize 5
        processedEvents.toList().sorted() shouldBe listOf(0, 1, 2, 3, 4)
        launched.cancel()
      }

      it("should await completion even when processing fails") {
        // Given
        val channel = AwaitableChannel<String>(outFactory)
        val processedEvents = ConcurrentLinkedQueue<String>()
        val failedEvents = ConcurrentLinkedQueue<String>()

        val countDownLatch = CountDownLatch(3) // Wait for all 3 events to start processing

        // Start consumer
        val launched =
          launch {
            channel.startConsumingEventsBlocking(
              process = { event ->
                countDownLatch.countDown()
                if (event == "fail") {
                  throw RuntimeException("Intentional failure")
                }
                processedEvents.add(event)
              },
              onProcessFailure = { event, _ ->
                failedEvents.add(event)
              },
            )
          }

        // When
        channel.enqueueEventOntoChannel("success1")
        channel.enqueueEventOntoChannel("fail")
        channel.enqueueEventOntoChannel("success2")

        // Make sure all events processing has started
        countDownLatch.await(60.seconds)
        delay(TINY_DELAY_POST_COUNT_DOWN_OF_LATCH)

        channel.await(60.seconds) // Should await even failed processing

        // Then
        processedEvents shouldHaveSize 2
        failedEvents shouldHaveSize 1
        processedEvents.toList().sorted() shouldBe listOf("success1", "success2")
        failedEvents.first() shouldBe "fail"

        launched.cancel()
      }

      it("should handle concurrent enqueueing and awaiting") {
        // Given
        val channel = AwaitableChannel<Int>(outFactory)
        val processedCount = AtomicInteger(0)

        val countDownLatch = CountDownLatch(50) // Wait for all 50 events to start processing

        // Start consumer
        val launched =
          launch {
            channel.startConsumingEventsBlocking(
              process = { event ->
                countDownLatch.countDown()
                processedCount.incrementAndGet()
              },
              onProcessFailure = { _, _ -> },
            )
          }

        // When - Enqueue events from multiple coroutines concurrently
        val jobs =
          (1..10).map { i ->
            launch {
              repeat(5) { j ->
                channel.enqueueEventOntoChannel(i * 10 + j)
              }
            }
          }

        // Wait for all enqueueing to complete
        jobs.forEach { it.join() }

        // Make sure all events are awaiting on delay prior to advancing time
        countDownLatch.await(60.seconds)
        delay(TINY_DELAY_POST_COUNT_DOWN_OF_LATCH)

        // Then await all processing to complete
        channel.await(60.seconds)

        // Should have processed 50 events (10 coroutines * 5 events each)
        processedCount.get() shouldBe 50
        launched.cancel()
      }

      it("should handle multiple sequential await calls") {
        // Given
        val channel = AwaitableChannel<String>(outFactory)
        val processedEvents = ConcurrentLinkedQueue<String>()

        val firstBatchLatch = CountDownLatch(2) // Wait for first 2 events
        val secondBatchLatch = CountDownLatch(2) // Wait for second 2 events

        // Start consumer
        val launched =
          launch {
            channel.startConsumingEventsBlocking(
              process = { event ->
                if (event.startsWith("batch1")) {
                  firstBatchLatch.countDown()
                } else {
                  secondBatchLatch.countDown()
                }
                processedEvents.add(event)
              },
              onProcessFailure = { _, _ -> },
            )
          }

        // When - First batch
        channel.enqueueEventOntoChannel("batch1-1")
        channel.enqueueEventOntoChannel("batch1-2")

        // Make sure first batch events processing has started
        firstBatchLatch.await(60.seconds)
        delay(TINY_DELAY_POST_COUNT_DOWN_OF_LATCH)

        channel.await(60.seconds) // Wait for first batch

        val firstBatchSize = processedEvents.size

        // When - Second batch
        channel.enqueueEventOntoChannel("batch2-1")
        channel.enqueueEventOntoChannel("batch2-2")

        // Make sure second batch events processing has started
        secondBatchLatch.await(60.seconds)
        delay(TINY_DELAY_POST_COUNT_DOWN_OF_LATCH)

        channel.await(60.seconds) // Wait for second batch

        // Then
        firstBatchSize shouldBe 2
        processedEvents shouldHaveSize 4
        processedEvents.count { it.startsWith("batch1") } shouldBe 2
        processedEvents.count { it.startsWith("batch2") } shouldBe 2
        launched.cancel()
      }

      it("should await immediately when no events are enqueued") {
        // Given
        val channel = AwaitableChannel<String>(outFactory)

        // Start consumer (but no events will be sent)
        val launched =
          launch {
            channel.startConsumingEventsBlocking(
              process = { _ -> },
              onProcessFailure = { _, _ -> },
            )
          }

        // When/Then - This should return immediately without blocking
        withTimeout(500.milliseconds) {
          channel.await(1.seconds) // Should complete immediately
        }

        launched.cancel()
      }

      it("should prevent multiple consumers") {
        // Given
        val channel = AwaitableChannel<String>(outFactory)
        var firstConsumerStarted = false
        var secondConsumerFailed = false

        // Start first consumer
        val launched =
          launch {
            try {
              firstConsumerStarted = true
              channel.startConsumingEventsBlocking(
                process = { _ -> delay(1000) }, // Long delay to keep consumer active
                onProcessFailure = { _, _ -> },
              )
            } catch (e: CancellationException) {
              throw e
            } catch (e: Exception) {
              // First consumer shouldn't fail
            }
          }
        while (!firstConsumerStarted) {
          delay(1)
        }

        // When - Try to start second consumer
        val secondLaunched =
          launch {
            try {
              channel.startConsumingEventsBlocking(
                process = { _ -> },
                onProcessFailure = { _, _ -> },
              )
            } catch (e: IllegalStateException) {
              secondConsumerFailed = true
            }
          }

        delay(100) // Give time for second consumer to fail

        // Then
        firstConsumerStarted shouldBe true
        secondConsumerFailed shouldBe true

        launched.cancel()
        secondLaunched.cancel()
      }
    }
  })
