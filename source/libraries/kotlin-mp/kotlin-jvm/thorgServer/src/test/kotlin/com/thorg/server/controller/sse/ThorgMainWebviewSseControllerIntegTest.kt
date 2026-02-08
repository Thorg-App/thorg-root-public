package com.thorg.server.controller.sse

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.orchestration.events.data.FocusActionOrigin
import com.thorg.core.orchestration.events.data.FocusedNoteChangedEvent
import com.thorg.core.shared.sse.SseEventTypes
import com.thorg.server.MicronautAsgardDescribeSpec
import com.thorg.server.sse.SseEventBroadcaster
import com.thorg.serverInterface.ThorgServerConstants
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Integration tests for SSE controllers.
 *
 * Verifies:
 * - SSE components are wired correctly in Micronaut context
 * - Event broadcasting works through the bridge
 */
@OptIn(ExperimentalKotest::class)
class ThorgMainWebviewSseControllerIntegTest : MicronautAsgardDescribeSpec({

    describe("ThorgMainWebviewSseController").config(enabledIf = { isIntegTestEnabled() }) {

        describe("GIVEN controllers are registered in Micronaut context") {

            it("THEN ThorgMainWebviewSseController is available") {
                val controller = applicationContext.findBean(ThorgMainWebviewSseController::class.java)
                controller.isPresent shouldBe true
            }

            it("THEN ThorgExtHostSseController is available") {
                val controller = applicationContext.findBean(ThorgExtHostSseController::class.java)
                controller.isPresent shouldBe true
            }
        }

        describe("GIVEN SseEventBroadcaster is available") {

            it("THEN broadcaster is registered as singleton") {
                val broadcaster = applicationContext.findBean(SseEventBroadcaster::class.java)
                broadcaster.isPresent shouldBe true
            }
        }

        describe("GIVEN a subscriber to ThorgMainWebview stream") {
            val broadcaster = applicationContext.getBean(SseEventBroadcaster::class.java)
            val received = mutableListOf<String>()
            val latch = CountDownLatch(1)

            val disposable = broadcaster.subscribe(com.thorg.core.shared.sse.SseStreamId.ThorgMainWebview)
                .subscribe {
                    received.add(it.eventType)
                    latch.countDown()
                }

            describe("WHEN FocusedNoteChangedEvent with VscodeEditor origin is emitted via kernel") {

                it("THEN subscriber receives NoteInFocusSseEvent") {
                    // VscodeEditor origin routes to ThorgMainWebview
                    thorgKernel.emitEvent(
                        FocusedNoteChangedEvent(
                            previousNoteId = "prev-note",
                            newNoteId = "new-note",
                            origin = FocusActionOrigin.VSCodeHostEditor,
                        )
                    )

                    // Wait for event to propagate through bridge
                    latch.await(5, TimeUnit.SECONDS)

                    received.firstOrNull() shouldBe SseEventTypes.NOTE_IN_FOCUS
                    disposable.dispose()
                }
            }
        }

        describe("GIVEN URL constants are defined") {

            it("THEN ThorgMainWebview path is /vsc/sse/per-view/thorg-main-webview") {
                ThorgServerConstants.Sse.PerView.THORG_MAIN_WEBVIEW shouldBe "/vsc/sse/per-view/thorg-main-webview"
            }

            it("THEN ThorgExtHost path is /vsc/sse/per-view/thorg-ext-host") {
                ThorgServerConstants.Sse.PerView.THORG_EXT_HOST shouldBe "/vsc/sse/per-view/thorg-ext-host"
            }
        }
    }
})
