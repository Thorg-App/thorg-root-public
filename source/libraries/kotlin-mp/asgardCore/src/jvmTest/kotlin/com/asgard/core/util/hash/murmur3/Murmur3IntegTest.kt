package com.asgard.core.util.hash.murmur3

import com.asgard.core.testTools.ContentGenerator
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.system.measureTimeMillis

/**
 * Refer to MurmurFileHasherImplIntegTest for how we got the hashes.
 * */
@OptIn(ExperimentalKotest::class)
class Murmur3IntegTest :
  AsgardDescribeSpec({

    val out = outFactory.getOutForClass(Murmur3IntegTest::class)

    describe("Murmur3StringHasher128Bit").config(isIntegTestEnabled()) {

      it("should work for string 'hello'") {
        val hash = "hello\n".toMurmur3Hash128Bit()

        hash.part1 shouldBe 9296782141903685389U
        hash.part2 shouldBe 12746131854552785574U
      }

      it("should work for string 'hello2'") {
        val hash = "hello2\n".toMurmur3Hash128Bit()

        hash.part1 shouldBe 5498515424318222024U
        hash.part2 shouldBe 4667434341956154042U
      }

      it("should speedily hash a string") {
        val testString = ContentGenerator.generateRandomString(1000)

        val millisTaken =
          measureTimeMillis {
            testString.toMurmur3Hash128Bit()
          }

        out.info("Time taken to hash 1000 character string: $millisTaken ms")

        millisTaken shouldBeLessThan 30
      }
    }
  })
