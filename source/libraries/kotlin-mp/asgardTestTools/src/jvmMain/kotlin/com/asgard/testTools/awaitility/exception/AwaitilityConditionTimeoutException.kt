package com.asgard.testTools.awaitility.exception

import com.asgard.core.exception.base.AsgardBaseException
import org.awaitility.core.ConditionTimeoutException

/** NOTE: this is NOT a
 * [CancellationException](http://www.glassthought.com/notes/0q84qdazu9qam5shlrthro5)
 *
 * This exception is thrown within tests when
 * [com.asgard.testTools.awaitility.AsgardAwaitility.wait] times out. */
class AwaitilityConditionTimeoutException(
  msg: String,
  cause: ConditionTimeoutException,
) : AsgardBaseException(msg, cause = cause)
