package com.thorg.server.controller.dev

import com.asgard.core.out.OutFactory
import com.thorg.core.shared.sse.SseIntegTestEvent
import com.thorg.server.context.withRequestContext
import com.thorg.server.sse.SseEventBroadcaster
import com.thorg.server.sse.SseEventIdFactory
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.SseTriggerTestEventRequest
import com.thorg.serverInterface.data.response.SseTriggerTestEventResponse
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post

/**
 * Dev endpoint to trigger a test SSE event.
 *
 * This bypasses normal business logic and directly broadcasts an
 * SseIntegTestEvent to the specified stream. Used for integration
 * testing of SSE event delivery.
 */
@Controller(ThorgServerConstants.UrlPath.Dev.SseTriggerTestEvent.PATH)
class DevControllerSseTriggerTestEvent(
    private val broadcaster: SseEventBroadcaster,
    private val eventIdFactory: SseEventIdFactory,
    outFactory: OutFactory,
) {
    private val out = outFactory.getOutForClass(DevControllerSseTriggerTestEvent::class)

    @Post
    suspend fun triggerTestEvent(
        @Body request: SseTriggerTestEventRequest,
    ): HttpResponse<SseTriggerTestEventResponse> = withRequestContext(out) {
        val eventId = eventIdFactory.nextId(request.streamId)

        val event = SseIntegTestEvent(
            eventId = eventId,
            timestampEventCreatedMillis = System.currentTimeMillis(),
            payload = request.payload,
        )

        broadcaster.broadcast(request.streamId, event)

        HttpResponse.ok(
            SseTriggerTestEventResponse(
                eventId = eventId.toString(),
                payload = request.payload,
            )
        )
    }
}
