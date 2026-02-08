package com.thorg.core.orchestration.events

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.util.verify
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.InstantiationErrorEvent

fun Event.toInstantiationErrorEvent(): InstantiationErrorEvent {
  val instantiationErrorEvent = this as? InstantiationErrorEvent

  verify(instantiationErrorEvent != null) {
    MessageWithValues(
      "Expected event to be of type InstantiationErrorEvent but was of type ${this::class}",
    )
  }

  return instantiationErrorEvent!!
}
