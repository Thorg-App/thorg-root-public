package com.asgard.core.util.hash

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

class Md5WithPrefixTest :
  AsgardDescribeSpec({
    describe("toMd5HashWithPrefix") {
      /**
       * ❯echo -n test | md5
       * 098f6bcd4621d373cade4e832627b4f6
       * */
      it("should return the correct hash for: test") {
        "test".toMd5HashWithPrefix() shouldBe "md5_098f6bcd4621d373cade4e832627b4f6"
      }
    }
  })
