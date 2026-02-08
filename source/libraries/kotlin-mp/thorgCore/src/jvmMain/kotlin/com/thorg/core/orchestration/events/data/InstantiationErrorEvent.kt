package com.thorg.core.orchestration.events.data

import com.asgard.core.data.SerializableThrowable
import com.asgard.core.data.toSerializableThrowable
import com.asgard.core.exception.base.AsgardBaseException
import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/**
 * [[EventType.InstantiationError]]
 **/
@Serializable
class InstantiationErrorEvent(
  val error: SerializableThrowable,
) : Event(EventType.InstantiationError) {
  constructor(asgardBaseException: AsgardBaseException) : this(
    asgardBaseException.toSerializableThrowable(),
  )
}
