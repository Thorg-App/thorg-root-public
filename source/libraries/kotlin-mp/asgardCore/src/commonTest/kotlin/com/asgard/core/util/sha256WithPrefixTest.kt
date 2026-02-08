package com.asgard.core.util

import com.asgard.core.util.hash.toSha256WithPrefix
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class sha256WithPrefixTest :
  DescribeSpec({
    describe("toSha256WithPrefix") {
      it("should return the expected formatted hash") {
      /*
      mac> echo -n "test" | shasum -a 256
      9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08
       */
        "test".toSha256WithPrefix() shouldBe "sha256_9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"
      }
    }
  })
