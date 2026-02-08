package com.thorg.core.orchestration.events.data

import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/** See [[EventType.DirectoriesAreNowBeingMonitored]] for more info about this event. */
@Serializable
class DirectoriesAreNowBeingMonitoredEvent : Event(EventType.DirectoriesAreNowBeingMonitored)
