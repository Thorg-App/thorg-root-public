package com.asgard.core.util

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldNotBe

class EnvKtTest :
  DescribeSpec({

    describe("env()") {
      it("should return the value of the environment variable") {
        env("PATH") shouldNotBe null
      }
    }
  })
