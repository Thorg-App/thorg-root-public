package com.asgard.core.util
import com.asgard.core.util.hash.toSha256
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class sha256Test :
  DescribeSpec({
    describe("toSha256") {
      it("should return the correct hash for: test") {
            /*
            mac> echo -n "test" | shasum -a 256
            9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08
             */
        "test".toSha256() shouldBe "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"
      }

      it("should return the correct hash for: awesome-note") {
            /*
            mac> echo -n "awesome-note" | shasum -a 256
                c1c5e9f96cdd3b28820d5d7fb4f39250af6a04b8ea587ac59dc6765f7b3e5ceb
             */
        "awesome-note".toSha256() shouldBe "c1c5e9f96cdd3b28820d5d7fb4f39250af6a04b8ea587ac59dc6765f7b3e5ceb"
      }
    }
  })
