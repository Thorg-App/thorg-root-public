package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.AsgardBaseException

class AsgardInTestsMaxAttemptsForWaitingReachedException(
  attemptsUsed: Int,
  lastTimeoutException: AsgardTimeoutException,
  additionalInfo: String,
) : AsgardBaseException(
    MessageWithValues(
      "Max attempts for waiting reached in tests. " +
        "attempts_used=[$attemptsUsed]. " +
        "additional_info=[$additionalInfo].",
      Val(lastTimeoutException, description = "last_timeout_exception"),
    ),
  )
