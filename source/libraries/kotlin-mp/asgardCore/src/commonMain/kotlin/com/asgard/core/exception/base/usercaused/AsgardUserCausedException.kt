package com.asgard.core.exception.base.usercaused

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.AsgardBaseException

/**
 * This is exception that is caused by the user and not by the ERROR in the system.
 *
 * For example user did not have the right permissions to do something.
 *
 * If its user caused error it's better to derive from this exception rather than
 * from AsgardBaseException. If you know the retry-ability profile of the type
 * of exception you are encountering, it's better to derive from more specific:
 * - [[AsgardUserCausedRetryableException]]
 * - [[AsgardUserCausedNonRetryableException]]
 * */
open class AsgardUserCausedException : AsgardBaseException {
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
  constructor(messageWithValues: MessageWithValues) : super(messageWithValues)
  constructor(messageWithValues: MessageWithValues, cause: Throwable) : super(messageWithValues, cause)
}
