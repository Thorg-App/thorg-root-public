package com.thorg.core.orchestration.events.data

import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/** Event payload for [[EventType.HierarchyIsReady]] */
@Serializable
class HierarchyIsReadyEvent : Event(EventType.HierarchyIsReady)
