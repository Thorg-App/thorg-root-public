package com.thorg.core.orchestration.events.data

import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/**
 * [[EventType.TestEventFromJSSide]]
 *
 * Test event to emit JS app-side code. This is used only to test the event system,
 * and should not be used in production.
 */
@Serializable
class TestFromJSSide : Event(EventType.TestEventFromJSSide)
