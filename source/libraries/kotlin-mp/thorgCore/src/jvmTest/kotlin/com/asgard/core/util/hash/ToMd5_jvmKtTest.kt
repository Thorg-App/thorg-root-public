package com.asgard.core.util.hash

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

class ToMd5_jvmKtTest :
  AsgardDescribeSpec({
    describe("toMd5Hash") {
      /**
       * ❯echo -n test | md5
       * 098f6bcd4621d373cade4e832627b4f6
       * */
      it("should return the correct hash for: test") {
        "test".toMd5Hash() shouldBe "098f6bcd4621d373cade4e832627b4f6"
      }

      it("should return the correct hash for: awesome-note") {
        /**
         * ❯echo -n awesome-note | md5
         * 0ed274686e6b88f2485dff642ebec6a4 */
        "awesome-note".toMd5Hash() shouldBe "0ed274686e6b88f2485dff642ebec6a4"
      }
    }
  })
