package com.asgard.core.extensions

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

class CollectionExtensionsKtTest :
  AsgardDescribeSpec({

    describe("safeZip") {
      it("should zip two collections of the same size") {
        val collection1 = listOf(1, 2, 3)
        val collection2 = listOf("a", "b", "c")

        val zipped =
          collection1.safeZip(
            collection2,
            { a, b -> a to b },
          )

        zipped shouldBe
          listOf(
            1 to "a",
            2 to "b",
            3 to "c",
          )
      }

      it("should throw when sizes are mismatched") {
        val collection1 = listOf(1, 2, 3)
        val collection2 = listOf("a", "b")

        shouldThrow<IllegalArgumentException> {
          collection1.safeZip(
            collection2,
            { a, b -> a to b },
          )
        }
      }
    }
    describe("onlyOneOrThrow") {
      it("should return the only element in a collection") {
        val collection = listOf(7)
        collection.onlyOneOrThrow() shouldBe 7
      }

      it("should throw an exception if the collection is empty") {
        val collection = emptyList<Int>()
        runCatching { collection.onlyOneOrThrow() }.isFailure shouldBe true
      }

      it("should throw an exception if the collection has more than one element") {
        val collection = listOf(1, 2)
        runCatching { collection.onlyOneOrThrow() }.isFailure shouldBe true
      }
    }

    describe("splitIntoChunks()") {

      it("should split a list into the specified number of chunks when size is divisible") {
        val list = listOf(1, 2, 3, 4, 5, 6)
        val chunks = list.splitIntoChunks(3)

        chunks shouldBe
          listOf(
            listOf(1, 2),
            listOf(3, 4),
            listOf(5, 6),
          )
      }

      it("should split a list into approximately equal chunks when size is not divisible") {
        val list = listOf(1, 2, 3, 4, 5, 6, 7)
        val chunks = list.splitIntoChunks(3)

        chunks shouldBe
          listOf(
            listOf(1, 2, 3),
            listOf(4, 5),
            listOf(6, 7),
          )
      }

      it("should return a single chunk when number of chunks is 1") {
        val list = listOf(1, 2, 3, 4, 5)
        val chunks = list.splitIntoChunks(1)

        chunks shouldBe listOf(list)
      }

      it("should return the same list with each element as a chunk when number of chunks equals list size") {
        val list = listOf(1, 2, 3, 4, 5)
        val chunks = list.splitIntoChunks(5)

        chunks shouldBe
          listOf(
            listOf(1),
            listOf(2),
            listOf(3),
            listOf(4),
            listOf(5),
          )
      }

      it("should handle an empty list and return an empty list of chunks") {
        val list = emptyList<Int>()
        val chunks = list.splitIntoChunks(3)

        chunks.shouldBeEmpty()
      }

      it("should handle where there arent enough source element to fill all chunks returning emmpyt lists") {
        val list = listOf(1, 2, 3)
        val chunks = list.splitIntoChunks(5)

        chunks shouldBe
          listOf(
            listOf(1),
            listOf(2),
            listOf(3),
            emptyList(),
            emptyList(),
          )
      }

      it("should throw an IllegalArgumentException if chunks is less than or equal to 0") {
        val list = listOf(1, 2, 3, 4, 5)

        val exception =
          shouldThrow<IllegalArgumentException> {
            list.splitIntoChunks(0)
          }
        exception.message shouldBe "Number of chunks must be greater than 0."
      }
    }
  })
