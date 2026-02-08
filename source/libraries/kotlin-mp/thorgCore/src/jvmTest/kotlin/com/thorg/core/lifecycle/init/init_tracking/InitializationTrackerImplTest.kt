package com.thorg.core.lifecycle.init.init_tracking

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.kernel.lifecycle.init.init_tracking.InitializationTrackerImpl
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class InitializationTrackerImplTest :
  AsgardDescribeSpec({
    describe("InitializationTrackerImpl error tracking") {
      it("WHEN getInitializationError() called on new tracker THEN returns null") {
        val tracker = InitializationTrackerImpl.create(outFactory)
        tracker.getInitializationError() shouldBe null
      }

      it("WHEN markInitializationFailed() called THEN getInitializationError() returns the error") {
        val tracker = InitializationTrackerImpl.create(outFactory)
        val exception = IllegalArgumentException("Test initialization error")

        tracker.markInitializationFailed(exception)

        val retrievedError = tracker.getInitializationError()
        retrievedError shouldNotBe null
        retrievedError!!.message shouldBe "Test initialization error"
      }
    }
  })
