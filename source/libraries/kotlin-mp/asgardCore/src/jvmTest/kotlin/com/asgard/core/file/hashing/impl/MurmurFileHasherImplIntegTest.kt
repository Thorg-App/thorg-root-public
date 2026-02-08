package com.asgard.core.file.hashing.impl

import com.asgard.core.testTools.ContentGenerator
import com.asgard.core.testTools.tmpFileInOutDirectory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.system.measureTimeMillis

/**
 * To test this we will use python for creating hashes to make sure they match
 *
 * I am using python virtual environment and needed to install 'mmh3' package.
 *
 * Then ran:
 * ```
 *   echo "hello" > /tmp/hi
 *   /Users/nickolaykondratyev/MY_PYTHON_VENV/bin/python3 -c 'import mmh3, sys; h1, h2 = divmod(mmh3.hash128(open(sys.argv[1], "rb").read()), 2**64); print(h1, h2)' /tmp/hi
 * ```
 *
 * To get the following outputs:
 * "hello\n" = 12746131854552785574 9296782141903685389
 * "hello2\n" = 4667434341956154042 5498515424318222024
 *
 * Notice python implementation gives hashes in different order. But we do not
 * care much about the order of part1/part2 as long as they are consistent.
 * */
@OptIn(ExperimentalKotest::class)
class MurmurFileHasherImplIntegTest :
  AsgardDescribeSpec({

    val out = outFactory.getOutForClass(MurmurFileHasherImplIntegTest::class)

    /**  */
    describe("MurmurFileHasherImplIntegTest").config(isIntegTestEnabled()) {
      val hasher = MurmurFileHasher128BitImpl()
      it("should work for file with 'hello'") {
        val hash =
          hasher.hashFileContents(
            tmpFileInOutDirectory().writeText("hello\n"),
          )

        hash.part1 shouldBe 9296782141903685389U
        hash.part2 shouldBe 12746131854552785574U
      }

      it("should work for file with 'hello2'") {
        val hash =
          hasher.hashFileContents(
            tmpFileInOutDirectory().writeText("hello2\n"),
          )

        hash.part1 shouldBe 5498515424318222024U
        hash.part2 shouldBe 4667434341956154042U
      }

      it("Should speedily hash a file with content") {
        val file = tmpFileInOutDirectory().writeText(ContentGenerator.generateRandomString(1000))

        val millisTaken =
          measureTimeMillis {
            hasher.hashFileContents(file)
          }

        out.info("Time taken to hash 1000 characters: $millisTaken ms")

        millisTaken shouldBeLessThan 100
      }
    }
  })
