package com.asgard.core.shared

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

/** Validated that [ ./gradlew build --parallel] at kotlin-mp fails if this test fails. */
class HiJsOnlyTest :
  StringSpec({
    "should perform basic arithmetic - addition" {
      val sum = 2 + 2
      sum shouldBe 4
    }
  })
