package com.asgard.core.threading

import com.asgard.core.out.Out
import com.asgard.core.threading.verification.WarningSingleThreadVerifier
import com.asgard.test.mock.Mocker
import io.kotest.core.spec.style.DescribeSpec

class WarningSingleThreadVerifierTest :
  DescribeSpec({

    describe("WarningSingleThreadVerifier") {
      val mockOut = Mocker.mock<Out>(relaxed = true)
      val verifier =
        WarningSingleThreadVerifier(
          out = mockOut,
          classHoldingVerifier = WarningSingleThreadVerifierTest::class,
        )

      it("[WarningSingleThreadVerifier] - entry exit no issues") {
        verifier.entry()
        verifier.exit()
      }

      it("two entries should not throw either we only expect a warning (that wee arent testing in this case)") {
        verifier.entry()
        verifier.entry()
      }
    }
  })
