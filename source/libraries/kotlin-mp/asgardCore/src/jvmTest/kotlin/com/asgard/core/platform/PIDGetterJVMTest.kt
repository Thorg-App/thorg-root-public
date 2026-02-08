package com.asgard.core.platform

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

class PIDGetterJVMTest :
  AsgardDescribeSpec({
    describe("PIDGetterJVM") {
      it("should return a valid positive PID") {
        // GIVEN
        val pidGetter = PIDGetterJVM()

        // WHEN
        val pid = pidGetter.getPID()

        // THEN
        pid shouldBeGreaterThan 0L
      }

      it("should return consistent PID on multiple calls (caching works)") {
        // GIVEN
        val pidGetter = PIDGetterJVM()

        // WHEN
        val pid1 = pidGetter.getPID()
        val pid2 = pidGetter.getPID()

        // THEN
        pid1 shouldBe pid2
      }

      it("should match ProcessHandle.current().pid()") {
        // GIVEN
        val pidGetter = PIDGetterJVM()
        val expectedPID = ProcessHandle.current().pid()

        // WHEN
        val actualPID = pidGetter.getPID()

        // THEN
        actualPID shouldBe expectedPID
      }
    }
  })
