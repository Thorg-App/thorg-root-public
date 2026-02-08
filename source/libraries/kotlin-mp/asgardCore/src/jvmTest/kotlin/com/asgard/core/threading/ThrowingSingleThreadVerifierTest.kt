package com.asgard.core.threading

import com.asgard.core.exception.surface.AsgardIllegalStateException
import com.asgard.core.threading.verification.ThrowingSingleThreadVerifier
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow

class ThrowingSingleThreadVerifierTest :
  AsgardDescribeSpec({

    describe("ThrowingSingleThreadVerifierTest") {
      val verifier =
        ThrowingSingleThreadVerifier(
          classHoldingVerifier = ThrowingSingleThreadVerifierTest::class,
        )
      it("[ThrowingSingleThreadVerifierTest] - entry exit no issues") {
        verifier.entry()
        verifier.exit()
      }

      it("two entries should throw") {
        shouldThrow<AsgardIllegalStateException> {
          verifier.entry()
          verifier.entry()
        }
      }
    }
  })
