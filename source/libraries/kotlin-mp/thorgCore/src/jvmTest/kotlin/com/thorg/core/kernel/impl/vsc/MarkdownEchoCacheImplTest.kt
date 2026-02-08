package com.thorg.core.kernel.impl.vsc

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.kernel.internalApi.vsc.DocumentHash
import com.thorg.core.kernel.internalApi.vsc.MarkdownChangeOrigin
import com.thorg.core.kernel.internalApi.vsc.MarkdownEchoDuration
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.milliseconds

class MarkdownEchoCacheImplTest : AsgardDescribeSpec({

    describe("MarkdownEchoCacheImpl") {
        val filePath = "/path/to/file.md"
        val contentHash = DocumentHash("abc123")

        describe("GIVEN fresh cache") {
            it("WHEN checking for echo without prior send THEN returns false (not echo)") {
                // GIVEN
                val cache = MarkdownEchoCacheImpl()

                // WHEN - Check if incoming from Webview is an echo (we never sent to Webview)
                val isEcho = cache.isIncomingEchoConsumesIfItIs(filePath, contentHash, MarkdownChangeOrigin.WebviewEditor)

                // THEN
                isEcho shouldBe false
            }
        }

        describe("GIVEN content sent to Webview") {
            it("WHEN same content received FROM Webview THEN detected as echo") {
                // GIVEN - Native sends to server, server broadcasts to Webview
                val cache = MarkdownEchoCacheImpl()
                cache.recordOutgoing(filePath, contentHash, sentTo = MarkdownChangeOrigin.WebviewEditor)

                // WHEN - Webview echoes back
                val isEcho = cache.isIncomingEchoConsumesIfItIs(filePath, contentHash, receivedFrom = MarkdownChangeOrigin.WebviewEditor)

                // THEN
                isEcho shouldBe true
            }

            it("WHEN same content received FROM NativeEditor THEN NOT detected as echo") {
                // GIVEN - We sent to Webview
                val cache = MarkdownEchoCacheImpl()
                cache.recordOutgoing(filePath, contentHash, sentTo = MarkdownChangeOrigin.WebviewEditor)

                // WHEN - Native sends same content (genuine edit, not echo)
                val isEcho = cache.isIncomingEchoConsumesIfItIs(filePath, contentHash, receivedFrom = MarkdownChangeOrigin.NativeEditor)

                // THEN - NOT an echo because we didn't send to Native
                isEcho shouldBe false
            }

            @AnchorPoint("anchor_point.4MK0Etf37eVvMsx3P4ueiuxV.E")
            it("WHEN echo detected THEN entry is consumed so subsequent same content is NOT echo") {
                // GIVEN
                val cache = MarkdownEchoCacheImpl()
                cache.recordOutgoing(filePath, contentHash, sentTo = MarkdownChangeOrigin.WebviewEditor)

                // WHEN - First: echo arrives and is detected
                val firstCheck = cache.isIncomingEchoConsumesIfItIs(filePath, contentHash, receivedFrom = MarkdownChangeOrigin.WebviewEditor)
                // Second: user in Webview makes genuine edit producing same content
                val secondCheck = cache.isIncomingEchoConsumesIfItIs(filePath, contentHash, receivedFrom = MarkdownChangeOrigin.WebviewEditor)

                // THEN
                firstCheck shouldBe true   // First was echo
                secondCheck shouldBe false // Second is genuine (entry was consumed)
            }
        }

        describe("GIVEN bidirectional flow") {
            it("WHEN Native→Webview then Webview→Native THEN both directions work correctly") {
                val cache = MarkdownEchoCacheImpl()
                val hashA = DocumentHash("hashA")
                val hashB = DocumentHash("hashB")

                // Step 1: Native sends A → broadcast to Webview
                cache.recordOutgoing(filePath, hashA, sentTo = MarkdownChangeOrigin.WebviewEditor)

                // Step 2: Webview echoes A back → should be dropped
                cache.isIncomingEchoConsumesIfItIs(filePath, hashA, receivedFrom = MarkdownChangeOrigin.WebviewEditor) shouldBe true

                // Step 3: Webview user edits to B → should be processed
                cache.isIncomingEchoConsumesIfItIs(filePath, hashB, receivedFrom = MarkdownChangeOrigin.WebviewEditor) shouldBe false
                cache.recordOutgoing(filePath, hashB, sentTo = MarkdownChangeOrigin.NativeEditor)

                // Step 4: Native echoes B back → should be dropped
                cache.isIncomingEchoConsumesIfItIs(filePath, hashB, receivedFrom = MarkdownChangeOrigin.NativeEditor) shouldBe true
            }
        }

        describe("GIVEN cache with short expiration") {
            it("WHEN entry expires THEN same content is no longer echo") {
                // GIVEN
                val shortDuration = MarkdownEchoDuration(50.milliseconds)
                val cache = MarkdownEchoCacheImpl(shortDuration)
                cache.recordOutgoing(filePath, contentHash, sentTo = MarkdownChangeOrigin.WebviewEditor)

                // WHEN - Wait for expiration
                Thread.sleep(100)

                // THEN - Not detected as echo after expiration
                val isEcho = cache.isIncomingEchoConsumesIfItIs(filePath, contentHash, receivedFrom = MarkdownChangeOrigin.WebviewEditor)
                isEcho shouldBe false
            }
        }

        describe("GIVEN cache with entries") {
            it("WHEN clear is called THEN previously sent content is no longer echo") {
                // GIVEN
                val cache = MarkdownEchoCacheImpl()
                cache.recordOutgoing(filePath, contentHash, sentTo = MarkdownChangeOrigin.WebviewEditor)
                cache.isIncomingEchoConsumesIfItIs(filePath, contentHash, receivedFrom = MarkdownChangeOrigin.WebviewEditor) shouldBe true

                // Re-record since the check consumed it
                cache.recordOutgoing(filePath, contentHash, sentTo = MarkdownChangeOrigin.WebviewEditor)

                // WHEN
                cache.clear()

                // THEN
                cache.isIncomingEchoConsumesIfItIs(filePath, contentHash, receivedFrom = MarkdownChangeOrigin.WebviewEditor) shouldBe false
            }
        }
    }
})
