package com.asgard.core.util.hash

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

/**
 * Use the following in terminal to get MD5 hash for strings:
 * ```
 * echo -n "your-string"  | md5sum
 * ```
 * */
class Md5KtTest :
  AsgardDescribeSpec({

    describe("toMd5HashWithPrefix") {
      val inputToExpectedOutputs =
        listOf(
          Pair("/Users/nkondrat/dendron_ws", "md5_bfb113b9ef7f032739733fab53f9cae1"),
          Pair("/Users/nkondrat/dendron_ws2", "md5_0ef6965437f2463e2403cd95a56c4d66"),
        )

      inputToExpectedOutputs.forEach { (input, output) ->
        it("WHEN calculating MD5 for [$input] should get $output") {
          input.toMd5HashWithPrefix() shouldBe output
        }
      }
    }
  })
