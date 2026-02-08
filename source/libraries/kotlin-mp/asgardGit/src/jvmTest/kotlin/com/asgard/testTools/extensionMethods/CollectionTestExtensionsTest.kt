package com.asgard.testTools.extensionMethods

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

/**
 * Unit tests for the [sample] extension function.
 *
 * These tests verify edge cases and normal behavior using the BDD style.
 */
class CollectionTestExtensionsTest :
  DescribeSpec({

    describe("sample extension function") {

      context("GIVEN a collection and a non-positive sample count") {
        it("WHEN sample is invoked THEN it should throw IllegalArgumentException") {
          // GIVEN
          val collection = listOf(1, 2, 3)
          // WHEN / THEN
          shouldThrow<IllegalArgumentException> {
            collection.sample(0)
          }
        }
      }

      context("GIVEN an empty collection") {
        it("WHEN sample is invoked THEN it should return an empty list") {
          // GIVEN
          val emptyCollection = emptyList<Int>()
          // WHEN / THEN
          emptyCollection.sample(5) shouldBe emptyList()
        }
      }

      context("GIVEN a collection with elements") {
        val collection = listOf(1, 2, 3, 4)

        context("WHEN sampleCount is greater than or equal to the collection size") {
          it("THEN it should return the full collection as a list") {
            // WHEN / THEN for sampleCount equal to size
            collection.sample(4) shouldContainExactly collection
            // WHEN / THEN for sampleCount greater than size
            collection.sample(5) shouldContainExactly collection
          }
        }

        context("WHEN sampleCount is 1") {
          it("THEN it should return a list containing only the first element") {
            // WHEN / THEN
            collection.sample(1) shouldContainExactly listOf(1)
          }
        }
      }

      context("GIVEN a collection with more elements than sampleCount") {
        val collection = (1..10).toList()

        context("WHEN sample is invoked with sampleCount = 5") {
          it("THEN it should return a best effort uniform sample including the first and last elements") {
            // GIVEN: collection of numbers from 1 to 10
            // WHEN: sampling 5 elements
            val result = collection.sample(5)

            // THEN: size is correct
            result.size shouldBe 5
            // THEN: first and last elements are included
            result.first() shouldBe collection.first()
            result.last() shouldBe collection.last()

            // Expected indices:
            // i = 0 -> index = 0, i = 1 -> index = 2, i = 2 -> index = 4, i = 3 -> index = 6, i = 4 -> index = 9
            result shouldContainExactly listOf(1, 3, 5, 7, 10)
          }
        }
      }

      context("GIVEN a collection with more elements than sampleCount does not divide") {
        val collection = (1..11).toList()

        context("WHEN sample is invoked with sampleCount = 5") {
          it("THEN it should return a best effort uniform sample including the first and last elements") {
            val result = collection.sample(5)
            // 11 does not divide evenly by 5, so the last chunk will be smaller
            result shouldContainExactly listOf(1, 3, 6, 8, 11)
          }
        }
      }

      context("GIVEN a collection with more elements than sampleCount does not divide") {
        val collection = (1..12).toList()

        context("WHEN sample is invoked with sampleCount = 5") {
          it("THEN it should return a best effort uniform sample including the first and last elements") {
            val result = collection.sample(5)
            // 11 does not divide evenly by 5, so the last chunk will be smaller
            result shouldContainExactly listOf(1, 3, 6, 9, 12)
          }
        }
      }
    }
  })
