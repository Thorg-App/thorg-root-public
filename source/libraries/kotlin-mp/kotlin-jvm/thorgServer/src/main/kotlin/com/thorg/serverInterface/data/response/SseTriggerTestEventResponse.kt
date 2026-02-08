package com.thorg.serverInterface.data.response

import io.micronaut.serde.annotation.Serdeable

/**
 * Response from the trigger test event endpoint.
 *
 * @property eventId The event ID that was generated for the triggered event.
 * @property payload Echo of the payload that was sent.
 */
@Serdeable
data class SseTriggerTestEventResponse(
    val eventId: String,
    val payload: String,
)
