package com.thorg.core.orchestration.events.data

import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/** [[EventType.LookupReady]] */
@Serializable
class LookupReadyEvent : Event(EventType.LookupReady)
