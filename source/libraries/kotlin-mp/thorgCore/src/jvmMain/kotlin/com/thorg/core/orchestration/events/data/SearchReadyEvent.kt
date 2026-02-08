package com.thorg.core.orchestration.events.data

import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/** [[EventType.SearchReady]] */
@Serializable
class SearchReadyEvent : Event(EventType.SearchReady)
