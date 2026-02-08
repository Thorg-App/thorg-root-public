package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.base.AsgardBaseException

/** Thrown WHEN SLA to do something was MISSED, BUT that something was DONE CORRECTLY.
 *
 *  Prompting use case versus just [[AsgardTimeoutException]], is testing to make sure
 *  we don't have deadlocks. For example if we retry entire test on [[AsgardTimeoutException]]
 *  we could mask a deadlock.
 *  */
class AsgardLateSuccessSLAMissException : AsgardBaseException {
  constructor(msg: String) : super(MessageWithValues(msg))
  constructor(messageWithValues: MessageWithValues) : super(messageWithValues)
  constructor(messageWithValues: MessageWithValues, cause: Throwable) : super(messageWithValues, cause)
  constructor(message: String, cause: Throwable) : super(MessageWithValues(message), cause)
}
