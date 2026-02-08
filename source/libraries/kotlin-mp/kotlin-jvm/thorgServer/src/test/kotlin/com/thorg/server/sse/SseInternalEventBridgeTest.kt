package com.thorg.server.sse

import com.asgard.testTools.InternalAsgardTestToolsFactory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.data.FocusActionOrigin
import com.thorg.core.orchestration.events.data.FocusedNoteChangedEvent
import com.thorg.core.shared.sse.NoteInFocusSseEvent
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseEventTypes
import com.thorg.core.shared.sse.SseStreamId
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot

/**
 * Tests for SseInternalEventBridge.
 *
 * Focus events are routed to the "other" view based on origin:
 * - [FocusActionOrigin.VSCodeHostEditor] → [SseStreamId.ThorgMainWebview]
 * - [FocusActionOrigin.ThorgMainWebview] → [SseStreamId.ThorgExtHost]
 */
class SseInternalEventBridgeTest : AsgardDescribeSpec({

    describe("SseInternalEventBridge") {

        describe("GIVEN bridge is initialized") {
            val thorgKernel = mockk<ThorgKernel>()
            val listenerSlot = slot<EventListener>()

            coEvery { thorgKernel.registerEventListener(capture(listenerSlot)) } returns Unit
            coEvery { thorgKernel.unregisterEventListener(any()) } returns Unit

            val broadcasterMock = MockBroadcaster()
            val eventIdFactory = SseEventIdFactory(serverStartTimeMillis = 1705555200000L)
            val outFactory = InternalAsgardTestToolsFactory.outFactory

            val bridge = SseInternalEventBridge(
                thorgKernel = thorgKernel,
                broadcaster = broadcasterMock,
                eventIdFactory = eventIdFactory,
                translators = listOf(FocusedNoteChangedSseTranslator()),
                outFactory = outFactory,
            )

            bridge.init()

            describe("WHEN FocusedNoteChangedEvent with VscodeEditor origin is emitted") {
                val focusedNoteEvent = FocusedNoteChangedEvent(
                    previousNoteId = "prev-note-id",
                    newNoteId = "new-note-id",
                    origin = FocusActionOrigin.VSCodeHostEditor,
                )

                listenerSlot.captured.eventHandler.let { handler ->
                    kotlinx.coroutines.runBlocking {
                        handler(focusedNoteEvent)
                    }
                }

                it("THEN NoteInFocusSseEvent is broadcast only to ThorgMainWebview") {
                    val mainWebviewEvent = broadcasterMock.broadcastedEvents[SseStreamId.ThorgMainWebview]
                        ?.firstOrNull() as? NoteInFocusSseEvent

                    mainWebviewEvent shouldBe mainWebviewEvent?.copy() // Not null check
                    mainWebviewEvent!!.noteId shouldBe "new-note-id"
                    mainWebviewEvent.previousNoteId shouldBe "prev-note-id"
                    mainWebviewEvent.eventType shouldBe SseEventTypes.NOTE_IN_FOCUS
                }

                it("THEN ThorgExtHost does NOT receive the event") {
                    val extHostEvent = broadcasterMock.broadcastedEvents[SseStreamId.ThorgExtHost]
                        ?.firstOrNull()

                    extHostEvent shouldBe null
                }

                it("THEN event ID uses correct stream name") {
                    val mainWebviewEvent = broadcasterMock.broadcastedEvents[SseStreamId.ThorgMainWebview]
                        ?.firstOrNull() as? NoteInFocusSseEvent

                    mainWebviewEvent!!.eventId.streamName shouldBe "ThorgMainWebview"
                }
            }

            describe("WHEN cleanup is called") {
                bridge.cleanup()

                it("THEN listener is unregistered from kernel") {
                    coVerify { thorgKernel.unregisterEventListener(any()) }
                }
            }
        }

        describe("GIVEN FocusedNoteChangedEvent with ThorgWebview origin") {
            val thorgKernel = mockk<ThorgKernel>()
            val listenerSlot = slot<EventListener>()

            coEvery { thorgKernel.registerEventListener(capture(listenerSlot)) } returns Unit
            coEvery { thorgKernel.unregisterEventListener(any()) } returns Unit

            val broadcasterMock = MockBroadcaster()
            val eventIdFactory = SseEventIdFactory(serverStartTimeMillis = 1705555200000L)
            val outFactory = InternalAsgardTestToolsFactory.outFactory

            val bridge = SseInternalEventBridge(
                thorgKernel = thorgKernel,
                broadcaster = broadcasterMock,
                eventIdFactory = eventIdFactory,
                translators = listOf(FocusedNoteChangedSseTranslator()),
                outFactory = outFactory,
            )

            bridge.init()

            describe("WHEN event is emitted with ThorgWebview origin") {
                val focusedNoteEvent = FocusedNoteChangedEvent(
                    previousNoteId = null,
                    newNoteId = "first-note-id",
                    origin = FocusActionOrigin.ThorgMainWebview,
                )

                kotlinx.coroutines.runBlocking {
                    listenerSlot.captured.eventHandler(focusedNoteEvent)
                }

                it("THEN NoteInFocusSseEvent is broadcast only to ThorgExtHost") {
                    val extHostEvent = broadcasterMock.broadcastedEvents[SseStreamId.ThorgExtHost]
                        ?.firstOrNull() as? NoteInFocusSseEvent

                    extHostEvent!!.previousNoteId shouldBe null
                    extHostEvent.noteId shouldBe "first-note-id"
                }

                it("THEN ThorgMainWebview does NOT receive the event") {
                    val mainWebviewEvent = broadcasterMock.broadcastedEvents[SseStreamId.ThorgMainWebview]
                        ?.firstOrNull()

                    mainWebviewEvent shouldBe null
                }
            }
        }
    }
})

/**
 * Simple mock broadcaster that records all broadcast events.
 */
private class MockBroadcaster : SseEventBroadcaster {
    val broadcastedEvents = mutableMapOf<SseStreamId, MutableList<SseEvent>>()

    override fun subscribe(streamId: SseStreamId): reactor.core.publisher.Flux<SseEvent> {
        return reactor.core.publisher.Flux.empty()
    }

    override fun broadcast(streamId: SseStreamId, event: SseEvent) {
        broadcastedEvents.getOrPut(streamId) { mutableListOf() }.add(event)
    }
}
