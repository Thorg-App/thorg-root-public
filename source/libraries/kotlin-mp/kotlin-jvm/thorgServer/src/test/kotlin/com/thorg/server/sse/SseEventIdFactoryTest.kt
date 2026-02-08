package com.thorg.server.sse

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.shared.sse.SseStreamId
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Tests for SseEventIdFactory.
 *
 * Uses AsgardDescribeSpec with GIVEN/WHEN/THEN pattern per JVM-only test conventions.
 */
class SseEventIdFactoryTest : AsgardDescribeSpec({

    describe("SseEventIdFactory") {

        describe("GIVEN a factory with fixed serverStartTimeMillis") {
            val fixedTime = 1705555200000L
            val factory = SseEventIdFactory(serverStartTimeMillis = fixedTime)

            describe("WHEN nextId is called for the same stream") {

                it("THEN IDs are sequential") {
                    val id1 = factory.nextId(SseStreamId.ThorgMainWebview)
                    val id2 = factory.nextId(SseStreamId.ThorgMainWebview)
                    val id3 = factory.nextId(SseStreamId.ThorgMainWebview)

                    id1.sequenceNum shouldBe 1L
                    id2.sequenceNum shouldBe 2L
                    id3.sequenceNum shouldBe 3L
                }

                it("THEN serverStartTimeMillis is consistent") {
                    val id1 = factory.nextId(SseStreamId.ThorgMainWebview)
                    val id2 = factory.nextId(SseStreamId.ThorgMainWebview)

                    id1.serverStartTimeMillis shouldBe fixedTime
                    id2.serverStartTimeMillis shouldBe fixedTime
                }

                it("THEN streamName matches the stream ID name") {
                    val id = factory.nextId(SseStreamId.ThorgMainWebview)

                    id.streamName shouldBe "ThorgMainWebview"
                }
            }

            describe("WHEN nextId is called for different streams") {

                it("THEN each stream has independent counters") {
                    // Use a fresh factory to ensure clean state
                    val freshFactory = SseEventIdFactory(serverStartTimeMillis = fixedTime)

                    val mainView1 = freshFactory.nextId(SseStreamId.ThorgMainWebview)
                    val mainView2 = freshFactory.nextId(SseStreamId.ThorgMainWebview)
                    val extHost1 = freshFactory.nextId(SseStreamId.ThorgExtHost)
                    val extHost2 = freshFactory.nextId(SseStreamId.ThorgExtHost)

                    mainView1.sequenceNum shouldBe 1L
                    mainView2.sequenceNum shouldBe 2L
                    extHost1.sequenceNum shouldBe 1L
                    extHost2.sequenceNum shouldBe 2L
                }

                it("THEN streamName differs between streams") {
                    val mainViewId = factory.nextId(SseStreamId.ThorgMainWebview)
                    val extHostId = factory.nextId(SseStreamId.ThorgExtHost)

                    mainViewId.streamName shouldBe "ThorgMainWebview"
                    extHostId.streamName shouldBe "ThorgExtHost"
                }
            }
        }

        describe("GIVEN concurrent access from multiple threads") {

            it("THEN no duplicate sequence numbers are generated") {
                val factory = SseEventIdFactory(serverStartTimeMillis = 1705555200000L)
                val threadCount = 10
                val idsPerThread = 100
                val allIds = java.util.concurrent.ConcurrentHashMap.newKeySet<Long>()
                val executor = Executors.newFixedThreadPool(threadCount)
                val latch = CountDownLatch(threadCount)

                repeat(threadCount) {
                    executor.submit {
                        try {
                            repeat(idsPerThread) {
                                val id = factory.nextId(SseStreamId.ThorgMainWebview)
                                allIds.add(id.sequenceNum)
                            }
                        } finally {
                            latch.countDown()
                        }
                    }
                }

                latch.await(10, TimeUnit.SECONDS)
                executor.shutdown()

                // All sequence numbers should be unique
                allIds.size shouldBe threadCount * idsPerThread
            }
        }

        describe("GIVEN factory with default serverStartTimeMillis") {

            it("THEN serverStartTimeMillis is approximately current time") {
                val beforeCreation = System.currentTimeMillis()
                val factory = SseEventIdFactory()
                val afterCreation = System.currentTimeMillis()

                val id = factory.nextId(SseStreamId.ThorgMainWebview)

                // serverStartTimeMillis should be between before and after
                (id.serverStartTimeMillis >= beforeCreation) shouldBe true
                (id.serverStartTimeMillis <= afterCreation) shouldBe true
            }
        }
    }
})
