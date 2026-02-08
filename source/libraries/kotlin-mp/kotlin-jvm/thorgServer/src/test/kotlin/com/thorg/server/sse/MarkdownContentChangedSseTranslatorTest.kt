package com.thorg.server.sse

import com.thorg.core.kernel.internalApi.vsc.MarkdownChangeOrigin
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.MarkdownContentChangedEvent
import com.thorg.core.shared.sse.MarkdownContentChangedSseEvent
import com.thorg.core.shared.sse.SseEventId
import com.thorg.core.shared.sse.SseEventTypes
import com.thorg.core.shared.sse.SseStreamId
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

/**
 * Unit tests for [MarkdownContentChangedSseTranslator].
 *
 * Note: Event emission from WebviewEditor is controlled at the source (ThorgMarkdownEditorModelImpl)
 * based on MarkdownEditorConfig.emitEventsFromWebviewToNative. By default, WebviewEditor events
 * are NOT emitted (VSCode file-watching handles this). This translator simply routes events
 * that DO reach it.
 */
class MarkdownContentChangedSseTranslatorTest : DescribeSpec({

    val translator = MarkdownContentChangedSseTranslator()

    describe("eventType") {
        it("THEN returns MarkdownContentChanged") {
            translator.eventType shouldBe EventType.MarkdownContentChanged
        }
    }

    describe("targetStreamsFor") {

        describe("GIVEN event with NativeEditor origin") {
            val event = MarkdownContentChangedEvent(
                filePath = "/test/path.md",
                markdown = "# Test",
                frontmatterJson = null,
                origin = MarkdownChangeOrigin.NativeEditor,
            )

            it("THEN routes to ThorgMainWebview stream") {
                translator.targetStreamsFor(event) shouldBe setOf(SseStreamId.ThorgMainWebview)
            }
        }

        describe("GIVEN event with WebviewEditor origin") {
            // Note: This event only reaches the translator if emission was enabled at source
            val event = MarkdownContentChangedEvent(
                filePath = "/test/path.md",
                markdown = "# Test",
                frontmatterJson = null,
                origin = MarkdownChangeOrigin.WebviewEditor,
            )

            it("THEN routes to ThorgExtHost stream") {
                translator.targetStreamsFor(event) shouldBe setOf(SseStreamId.ThorgExtHost)
            }
        }
    }

    describe("translate") {

        describe("GIVEN event with all fields populated") {
            val event = MarkdownContentChangedEvent(
                filePath = "/vault/notes/test.md",
                markdown = "# Test Note\n\nContent here.",
                frontmatterJson = """{"id": "test-id", "title": "Test Note"}""",
                origin = MarkdownChangeOrigin.NativeEditor,
            )
            val mockEventIdFactory = mockk<SseEventIdFactory>()
            val testEventId = SseEventId(
                serverStartTimeMillis = 1234567890L,
                streamName = "ThorgMainWebview",
                sequenceNum = 1,
            )
            every { mockEventIdFactory.nextId(any()) } returns testEventId

            it("THEN creates SSE event with correct fields") {
                val sseEvent = translator.translate(
                    event,
                    SseStreamId.ThorgMainWebview,
                    mockEventIdFactory,
                )

                val markdownEvent = sseEvent as MarkdownContentChangedSseEvent
                markdownEvent.eventId shouldBe testEventId
                markdownEvent.eventType shouldBe SseEventTypes.MARKDOWN_CONTENT_CHANGED
                markdownEvent.filePath shouldBe "/vault/notes/test.md"
                markdownEvent.markdown shouldBe "# Test Note\n\nContent here."
                markdownEvent.frontmatterJson shouldBe """{"id": "test-id", "title": "Test Note"}"""
            }
        }

        describe("GIVEN event without frontmatter") {
            val event = MarkdownContentChangedEvent(
                filePath = "/vault/notes/simple.md",
                markdown = "# Simple Note",
                frontmatterJson = null,
                origin = MarkdownChangeOrigin.WebviewEditor,
            )
            val mockEventIdFactory = mockk<SseEventIdFactory>()
            val testEventId = SseEventId(
                serverStartTimeMillis = 1234567890L,
                streamName = "ThorgExtHost",
                sequenceNum = 2,
            )
            every { mockEventIdFactory.nextId(any()) } returns testEventId

            it("THEN creates SSE event with null frontmatterJson") {
                val sseEvent = translator.translate(
                    event,
                    SseStreamId.ThorgExtHost,
                    mockEventIdFactory,
                ) as MarkdownContentChangedSseEvent

                sseEvent.frontmatterJson shouldBe null
            }
        }
    }
})
