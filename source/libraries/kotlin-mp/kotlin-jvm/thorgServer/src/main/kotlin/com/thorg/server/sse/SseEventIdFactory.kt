package com.thorg.server.sse

import com.thorg.core.shared.sse.SseEventId
import com.thorg.core.shared.sse.SseStreamId
import io.micronaut.context.annotation.Factory
import jakarta.inject.Singleton
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Factory for generating SSE event IDs.
 *
 * Thread-safe. Each stream maintains its own sequence counter.
 */
class SseEventIdFactory(
    private val serverStartTimeMillis: Long = System.currentTimeMillis(),
) {
    private val counters = ConcurrentHashMap<SseStreamId, AtomicLong>()

    /**
     * Generates the next event ID for the given stream.
     */
    fun nextId(streamId: SseStreamId): SseEventId = SseEventId(
        serverStartTimeMillis = serverStartTimeMillis,
        streamName = streamId.name,
        sequenceNum = counters
            .computeIfAbsent(streamId) { AtomicLong(0) }
            .incrementAndGet(),
    )
}

/**
 * Micronaut factory for SseEventIdFactory.
 */
@Factory
class SseEventIdFactoryProvider {
    @Singleton
    fun sseEventIdFactory(): SseEventIdFactory = SseEventIdFactory()
}
