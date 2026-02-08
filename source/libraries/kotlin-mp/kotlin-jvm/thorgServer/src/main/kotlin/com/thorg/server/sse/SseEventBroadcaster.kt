package com.thorg.server.sse

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseStreamId
import jakarta.inject.Singleton
import kotlinx.coroutines.runBlocking
import reactor.core.publisher.Flux
import reactor.core.publisher.Sinks
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages SSE event broadcasting to multiple subscribers.
 *
 * ## Why Flux Instead of Kotlin Flow?
 *
 * This interface uses Reactor `Flux` rather than Kotlin `Flow` because:
 *
 * 1. **Micronaut SSE API Requirement**: Micronaut's SSE endpoints return `Flux<Event<T>>`.
 *    Using Flux directly avoids conversion overhead.
 *
 * 2. **No Benefit from Flow Conversion**: For this localhost single-client scenario,
 *    converting between Flow and Flux via `kotlinx-coroutines-reactor` adds complexity
 *    without providing meaningful benefits.
 *
 * 3. **Reactor Sinks Integration**: The `Sinks.Many` API provides `directBestEffort()`
 *    which handles backpressure appropriately for our use case - explicit drops with
 *    logging rather than unbounded buffering.
 */
interface SseEventBroadcaster {
    /**
     * Subscribe to events for the given stream.
     * Each call returns a new Flux that receives events broadcast to this stream.
     */
    fun subscribe(streamId: SseStreamId): Flux<SseEvent>

    /**
     * Broadcast an event to all subscribers of the given stream.
     */
    fun broadcast(streamId: SseStreamId, event: SseEvent)
}

/**
 * Thread-safe implementation using Reactor Sinks.
 *
 * Uses ConcurrentHashMap.computeIfAbsent for thread-safe lazy initialization of sinks.
 */
@Singleton
class SseEventBroadcasterImpl(
    outFactory: OutFactory,
) : SseEventBroadcaster {
    private val out = outFactory.getOutForClass(SseEventBroadcasterImpl::class)
    private val sinks = ConcurrentHashMap<SseStreamId, Sinks.Many<SseEvent>>()

    override fun subscribe(streamId: SseStreamId): Flux<SseEvent> {
        return getOrCreateSink(streamId).asFlux()
    }

    override fun broadcast(streamId: SseStreamId, event: SseEvent) {
        val sink = getOrCreateSink(streamId)
        val result = sink.tryEmitNext(event)
        // FAIL_ZERO_SUBSCRIBER is expected during startup before clients connect - not an error
        if (result.isFailure && result != Sinks.EmitResult.FAIL_ZERO_SUBSCRIBER) {
            runBlocking {
                out.warn("sse_emit_failed", Val(result.name, ValType.STRING_USER_AGNOSTIC))
            }
        }
    }

    private fun getOrCreateSink(streamId: SseStreamId): Sinks.Many<SseEvent> {
        return sinks.computeIfAbsent(streamId) {
            // directBestEffort per d05: explicit drops with logging,
            // no unbounded buffering risk for localhost single-client
            Sinks.many().multicast().directBestEffort()
        }
    }
}
