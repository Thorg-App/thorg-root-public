package com.asgard

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

/**
 * Example test demonstrating JS-compatible test style.
 *
 * IMPORTANT: Use FLAT structure (no nesting).
 *
 * Nested structures DO NOT work on JS target, including:
 * - 🚫 DescribeSpec with describe/it blocks
 * - 🚫 FunSpec with context blocks
 * - 🚫 Any other nesting constructs
 *
 * See
 * [Kotest JS: does NOT support nested tests ⚠️ ->  Use flat StringSpec ✅](thorg://notes/xarnujw1n9wca0bo5dsevp5)
 * for full details.
 *
 * Run commands:
 * - JVM only: ./gradlew asgardCoreShared:jvmTest --tests com.asgard.HiTest
 * - JS only:  ./gradlew asgardCoreShared:jsTest (--tests flag not supported for JS)
 * - Both:     ./gradlew asgardCoreShared:jvmTest asgardCoreShared:jsTest
 *
 * ### Validation
 * Validated that [ ./gradlew build --parallel] at kotlin-mp fails if this test fails.
 *
 * @AnchorPoint("anchor_point.IfnIeNsjMG1WjRYLkg2kvFTr")
 */
@Suppress("ClassName")
class SampleClass__method1__Test :
  StringSpec({

    "method1 SHOULD ..." {
      val sum = 2 + 2
      sum shouldBe 4
    }

    "some other test name..." {
      val product = 3 * 3
      product shouldBe 9
    }
  })

@Suppress("ClassName")
class SampleClass__method2__Test :
  StringSpec({

    "testing xyz" {
      "xyz" shouldBe "xyz"
    }

    "testing abc" {
      "abc" shouldBe "abc"
    }
  })
