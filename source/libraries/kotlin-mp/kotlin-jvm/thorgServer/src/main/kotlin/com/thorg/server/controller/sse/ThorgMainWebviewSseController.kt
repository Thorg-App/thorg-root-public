package com.thorg.server.controller.sse

import com.asgard.core.out.OutFactory
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseStreamId
import com.thorg.server.context.REQUEST_ID_ATTRIBUTE
import com.thorg.server.sse.SseFluxBuilder
import com.thorg.serverInterface.ThorgServerConstants
import io.micronaut.http.HttpRequest
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.sse.Event
import reactor.core.publisher.Flux

@Controller(ThorgServerConstants.Sse.PerView.THORG_MAIN_WEBVIEW)
class ThorgMainWebviewSseController(
    private val fluxBuilder: SseFluxBuilder,
    outFactory: OutFactory,
) {
    private val out = outFactory.getOutForClass(ThorgMainWebviewSseController::class)

    /**
     * SSE stream endpoint for main Thorg webview.
     *
     * Note: This method is NOT suspend because it returns a Reactor Flux directly.
     * Micronaut suspend functions are for methods returning domain objects that
     * Micronaut wraps in reactive types. For SSE, we provide the Flux ourselves.
     *
     * CRITICAL: Request ID must be captured here, BEFORE returning the Flux,
     * because Micronaut's ServerRequestContext is not available inside Flux operators.
     */
    @Get(produces = [MediaType.TEXT_EVENT_STREAM])
    fun stream(request: HttpRequest<*>): Flux<Event<SseEvent>> {
        val requestId = request.getAttribute(REQUEST_ID_ATTRIBUTE, String::class.java)
            .orElse("unknown")
        return fluxBuilder.build(SseStreamId.ThorgMainWebview, requestId, out)
    }
}
