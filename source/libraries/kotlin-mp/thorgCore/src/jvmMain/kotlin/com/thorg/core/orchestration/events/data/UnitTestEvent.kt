package com.thorg.core.orchestration.events.data

import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/** [[EventType.EventForUnitTest]] */
@Serializable
class UnitTestEvent(
  val childConstructorProperty: String = "default-value",
  val message: String = "",
) : Event(EventType.EventForUnitTest)
