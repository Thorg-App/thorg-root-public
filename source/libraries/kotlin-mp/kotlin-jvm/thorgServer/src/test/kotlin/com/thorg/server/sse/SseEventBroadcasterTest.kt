package com.thorg.server.sse

import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.thorg.core.shared.sse.SseStreamId
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import com.asgard.testTools.awaitility.AsgardAwaitility
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

/**
 * Tests for SseEventBroadcaster.
 */
class SseEventBroadcasterTest : AsgardDescribeSpec(
    config = AsgardDescribeSpecConfig(autoClearOutLinesAfterTest = true),
    body = {

    describe("SseEventBroadcaster") {

        describe("GIVEN broadcaster with no subscribers") {

            // FAIL_ZERO_SUBSCRIBER is expected during startup before clients connect.
            // This is not a true failure - no warning should be logged.
            it("WHEN broadcast THEN no warning is logged (expected condition)") {
                val broadcaster = SseEventBroadcasterImpl(outFactory)
                val event = SseTestFactory.createNoteInFocusEvent(1L, "note-1", null)

                broadcaster.broadcast(SseStreamId.ThorgMainWebview, event)

                // Verify NO warning logged - zero subscribers is expected at startup
                val warnings = getOutLines().filter { it.logLevel == LogLevel.WARN }
                warnings shouldBe emptyList()
            }
        }

        describe("GIVEN one subscriber to a stream") {
            val broadcaster = SseEventBroadcasterImpl(outFactory)
            val event = SseTestFactory.createNoteInFocusEvent(1L, "note-1", null)

            describe("WHEN broadcast to that stream") {

                it("THEN subscriber receives event") {
                    val flux = broadcaster.subscribe(SseStreamId.ThorgMainWebview)
                    val received = mutableListOf<String>()

                    // Subscribe to collect events
                    val disposable = flux.subscribe { received.add(it.eventId.toString()) }

                    broadcaster.broadcast(SseStreamId.ThorgMainWebview, event)

                    AsgardAwaitility.wait()
                        .atMost(2.seconds)
                        .until { received.size == 1 }

                    received shouldContainExactly listOf(event.eventId.toString())
                    disposable.dispose()
                }
            }
        }

        describe("GIVEN multiple subscribers to the same stream") {
            val broadcaster = SseEventBroadcasterImpl(outFactory)
            val event = SseTestFactory.createNoteInFocusEvent(1L, "note-1", null)

            describe("WHEN broadcast to that stream") {

                it("THEN all subscribers receive the event") {
                    val received1 = mutableListOf<String>()
                    val received2 = mutableListOf<String>()

                    val disposable1 = broadcaster.subscribe(SseStreamId.ThorgMainWebview)
                        .subscribe { received1.add(it.eventId.toString()) }
                    val disposable2 = broadcaster.subscribe(SseStreamId.ThorgMainWebview)
                        .subscribe { received2.add(it.eventId.toString()) }

                    broadcaster.broadcast(SseStreamId.ThorgMainWebview, event)

                    AsgardAwaitility.wait()
                        .atMost(2.seconds)
                        .until { received1.size == 1 && received2.size == 1 }

                    received1 shouldContainExactly listOf(event.eventId.toString())
                    received2 shouldContainExactly listOf(event.eventId.toString())

                    disposable1.dispose()
                    disposable2.dispose()
                }
            }
        }

        describe("GIVEN subscribers to different streams") {
            val broadcaster = SseEventBroadcasterImpl(outFactory)
            val event = SseTestFactory.createNoteInFocusEvent(1L, "note-1", null)

            describe("WHEN broadcast to one stream") {

                it("THEN only that stream's subscribers receive event") {
                    val receivedMainWebview = mutableListOf<String>()
                    val receivedExtHost = mutableListOf<String>()

                    val disposable1 = broadcaster.subscribe(SseStreamId.ThorgMainWebview)
                        .subscribe { receivedMainWebview.add(it.eventId.toString()) }
                    val disposable2 = broadcaster.subscribe(SseStreamId.ThorgExtHost)
                        .subscribe { receivedExtHost.add(it.eventId.toString()) }

                    broadcaster.broadcast(SseStreamId.ThorgMainWebview, event)

                    AsgardAwaitility.wait()
                        .atMost(2.seconds)
                        .until { receivedMainWebview.size == 1 }

                    receivedMainWebview shouldContainExactly listOf(event.eventId.toString())
                    receivedExtHost shouldBe emptyList()

                    disposable1.dispose()
                    disposable2.dispose()
                }
            }
        }

        describe("GIVEN concurrent broadcasts") {

            // With directBestEffort(), concurrent emits may result in FAIL_NON_SERIALIZED warnings.
            // This is expected and acceptable for localhost single-client (per d05).
            it("THEN broadcasts complete without error").config(
                extensions = listOf(logCheckOverrideAllow(LogLevel.WARN))
            ) {
                val broadcaster = SseEventBroadcasterImpl(outFactory)
                val eventCount = 100
                val received = java.util.concurrent.ConcurrentHashMap.newKeySet<Long>()
                val executor = Executors.newFixedThreadPool(4)
                val broadcastLatch = CountDownLatch(eventCount)

                val disposable = broadcaster.subscribe(SseStreamId.ThorgMainWebview)
                    .subscribe { received.add(it.eventId.sequenceNum) }

                repeat(eventCount) { i ->
                    executor.submit {
                        try {
                            val event = SseTestFactory.createNoteInFocusEvent(i.toLong(), "note-$i", null)
                            broadcaster.broadcast(SseStreamId.ThorgMainWebview, event)
                        } finally {
                            broadcastLatch.countDown()
                        }
                    }
                }

                // Wait for all broadcasts to complete
                broadcastLatch.await(5, TimeUnit.SECONDS)
                executor.shutdown()

                // With directBestEffort(), events may be dropped if emitted before subscriber is ready.
                // This is acceptable for localhost single-client (per d05). The key test is no errors occur.
                AsgardAwaitility.wait()
                    .atMost(2.seconds)
                    .until { received.isNotEmpty() }

                received.size shouldBeGreaterThan 0

                disposable.dispose()
            }
        }
    }
})
