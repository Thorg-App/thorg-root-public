package com.thorg.server.sse

import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventListenerImpl
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import io.micronaut.context.annotation.Context
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import jakarta.inject.Singleton
import kotlinx.coroutines.runBlocking

/**
 * Bridges internal ThorgKernel events to SSE events.
 *
 * Routes events from ThorgKernel through registered [SseEventTranslator]s
 * to the appropriate SSE streams.
 *
 * Uses @Context to initialize on startup (consistent with ServerThorgAppFactory pattern).
 */
@Context
@Singleton
class SseInternalEventBridge(
    private val thorgKernel: ThorgKernel,
    private val broadcaster: SseEventBroadcaster,
    private val eventIdFactory: SseEventIdFactory,
    private val translators: List<SseEventTranslator<*>>,
    outFactory: OutFactory,
) {
    private val out = outFactory.getOutForClass(SseInternalEventBridge::class)
    private lateinit var eventListener: EventListener

    // Map EventType to its translator for O(1) lookup
    private val translatorMap: Map<EventType, SseEventTranslator<*>> by lazy {
        translators.associateBy { it.eventType }
    }

    @PostConstruct
    fun init() {
        // Note: runBlocking is acceptable here - consistent with ServerThorgAppFactory pattern.
        // registerEventListener is simple synchronous code marked suspend for API consistency.
        runBlocking {
            eventListener = createEventListener()
            thorgKernel.registerEventListener(eventListener)
            out.info("sse_bridge_registered")
        }
    }

    @PreDestroy
    fun cleanup() {
        runBlocking {
            thorgKernel.unregisterEventListener(eventListener)
            out.info("sse_bridge_unregistered")
        }
    }

    private fun createEventListener(): EventListener {
        val eventTypes = translators.map { it.eventType }.toSet()
        return EventListenerImpl(
            sourceComponentName = "SseInternalEventBridge",
            eventTypes = eventTypes,
            eventHandler = { event -> handleEvent(event) },
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun handleEvent(event: Event) {
        val translator = translatorMap[event.eventType] as? SseEventTranslator<Event>
            ?: return  // No translator registered for this event type

        for (streamId in translator.targetStreamsFor(event)) {
            val sseEvent = translator.translate(event, streamId, eventIdFactory)
            broadcaster.broadcast(streamId, sseEvent)
        }
    }
}
