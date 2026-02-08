package com.asgard.testTools.awaitility

import com.asgard.testTools.awaitility.exception.AwaitilityConditionTimeoutException
import org.awaitility.Awaitility

/** Wrapper around Awaitility.  */
class AsgardAwaitility {
  companion object {
    /**
     * If times out waiting for [AsgardConditionFactory.until]
     * then [AwaitilityConditionTimeoutException] will be thrown. */
    fun wait(): AsgardConditionFactory = AsgardConditionFactory(Awaitility.await())
  }
}
