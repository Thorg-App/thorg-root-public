package com.thorg.core.orchestration.events

import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe

class EventTypeTest :
  AsgardDescribeSpec({

    describe("getEventLogLevel()") {
      it("Must not be ERROR due to circular causing circular emission.") {
        // See [ErrorLogEventOutConsumer](thorg://notes/wads8kfnnfn95r3rg3m5eue)
        // anchor points why we cannot log at ERROR.
        EventType.InstantiationError.isError shouldBe true
        EventType.InstantiationError.getEventLogLevel().logLevelNumValue shouldBeLessThan LogLevel.ERROR.logLevelNumValue
      }
    }
  })
