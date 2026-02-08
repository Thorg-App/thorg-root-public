package com.thorg.server.sse

import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.NativeEditorFrontmatterIssueEvent
import com.thorg.core.shared.sse.NativeEditorFrontmatterIssueType
import com.thorg.core.shared.sse.NativeEditorFrontmatterIssueSseEvent
import com.thorg.core.shared.sse.SseEventId
import com.thorg.core.shared.sse.SseEventTypes
import com.thorg.core.shared.sse.SseStreamId
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

/**
 * Unit tests for [NativeEditorFrontmatterIssueSseTranslator].
 */
class NativeEditorFrontmatterIssueSseTranslatorTest : DescribeSpec({

    val translator = NativeEditorFrontmatterIssueSseTranslator()

    describe("eventType") {
        it("THEN returns NativeEditorFrontmatterIssue") {
            translator.eventType shouldBe EventType.NativeEditorFrontmatterIssue
        }
    }

    describe("targetStreamsFor") {

        describe("GIVEN event with FRONTMATTER_NOT_PRESENT issue") {
            val event = NativeEditorFrontmatterIssueEvent(
                filePath = "/test/path.md",
                issueType = NativeEditorFrontmatterIssueType.FRONTMATTER_NOT_PRESENT,
                reason = null,
            )

            it("THEN routes to ThorgMainWebview stream") {
                translator.targetStreamsFor(event) shouldBe setOf(SseStreamId.ThorgMainWebview)
            }
        }

        describe("GIVEN event with FRONTMATTER_MISSING_ID issue") {
            val event = NativeEditorFrontmatterIssueEvent(
                filePath = "/test/path.md",
                issueType = NativeEditorFrontmatterIssueType.FRONTMATTER_MISSING_ID,
                reason = null,
            )

            it("THEN routes to ThorgMainWebview stream") {
                translator.targetStreamsFor(event) shouldBe setOf(SseStreamId.ThorgMainWebview)
            }
        }

        describe("GIVEN event with FRONTMATTER_MALFORMED issue") {
            val event = NativeEditorFrontmatterIssueEvent(
                filePath = "/test/path.md",
                issueType = NativeEditorFrontmatterIssueType.FRONTMATTER_MALFORMED,
                reason = "Invalid YAML",
            )

            it("THEN routes to ThorgMainWebview stream") {
                translator.targetStreamsFor(event) shouldBe setOf(SseStreamId.ThorgMainWebview)
            }
        }
    }

    describe("translate") {

        describe("GIVEN event with FRONTMATTER_NOT_PRESENT issue") {
            val event = NativeEditorFrontmatterIssueEvent(
                filePath = "/vault/notes/test.md",
                issueType = NativeEditorFrontmatterIssueType.FRONTMATTER_NOT_PRESENT,
                reason = null,
            )
            val mockEventIdFactory = mockk<SseEventIdFactory>()
            val testEventId = SseEventId(
                serverStartTimeMillis = 1234567890L,
                streamName = "ThorgMainWebview",
                sequenceNum = 1,
            )
            every { mockEventIdFactory.nextId(any()) } returns testEventId

            it("THEN creates SSE event with correct fields and null reason") {
                val sseEvent = translator.translate(
                    event,
                    SseStreamId.ThorgMainWebview,
                    mockEventIdFactory,
                )

                val issueEvent = sseEvent as NativeEditorFrontmatterIssueSseEvent
                issueEvent.eventId shouldBe testEventId
                issueEvent.eventType shouldBe SseEventTypes.NATIVE_EDITOR_FRONTMATTER_ISSUE
                issueEvent.filePath shouldBe "/vault/notes/test.md"
                issueEvent.issueType shouldBe NativeEditorFrontmatterIssueType.FRONTMATTER_NOT_PRESENT
                issueEvent.reason shouldBe null
            }
        }

        describe("GIVEN event with FRONTMATTER_MALFORMED issue and reason") {
            val event = NativeEditorFrontmatterIssueEvent(
                filePath = "/vault/notes/broken.md",
                issueType = NativeEditorFrontmatterIssueType.FRONTMATTER_MALFORMED,
                reason = "Invalid YAML frontmatter: unexpected character",
            )
            val mockEventIdFactory = mockk<SseEventIdFactory>()
            val testEventId = SseEventId(
                serverStartTimeMillis = 1234567890L,
                streamName = "ThorgMainWebview",
                sequenceNum = 2,
            )
            every { mockEventIdFactory.nextId(any()) } returns testEventId

            it("THEN creates SSE event with reason populated") {
                val sseEvent = translator.translate(
                    event,
                    SseStreamId.ThorgMainWebview,
                    mockEventIdFactory,
                ) as NativeEditorFrontmatterIssueSseEvent

                sseEvent.issueType shouldBe NativeEditorFrontmatterIssueType.FRONTMATTER_MALFORMED
                sseEvent.reason shouldBe "Invalid YAML frontmatter: unexpected character"
            }
        }
    }
})
