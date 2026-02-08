package com.thorg.core.lifecycle.init.verify.singleProcess

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.NoOpSingleProcessPerWorkspaceVerifier
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

class NoOpSingleProcessPerWorkspaceVerifierTest :
  AsgardDescribeSpec({

    describe("NoOpSingleProcessPerWorkspaceVerifier") {

      describe("GIVEN INSTANCE singleton") {
        it("THEN should return the same instance") {
          val instance1 = NoOpSingleProcessPerWorkspaceVerifier.INSTANCE
          val instance2 = NoOpSingleProcessPerWorkspaceVerifier.INSTANCE

          instance1 shouldBeSameInstanceAs instance2
        }
      }

      describe("GIVEN hasVerified property") {
        it("THEN should always return true") {
          val verifier = NoOpSingleProcessPerWorkspaceVerifier()

          verifier.hasVerified shouldBe true
        }
      }

      describe("GIVEN verifyRecordSideEffects is called") {
        it("THEN should complete without exception (no-op)") {
          val verifier = NoOpSingleProcessPerWorkspaceVerifier()

          // Should not throw
          verifier.verifyRecordSideEffects()

          // hasVerified should still be true
          verifier.hasVerified shouldBe true
        }
      }

      describe("GIVEN close is called") {
        it("THEN should complete without exception (no-op)") {
          val verifier = NoOpSingleProcessPerWorkspaceVerifier()

          // Should not throw
          verifier.close()
        }
      }
    }
  })
