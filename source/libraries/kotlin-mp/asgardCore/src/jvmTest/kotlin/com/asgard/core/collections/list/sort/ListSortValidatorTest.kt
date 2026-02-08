package com.asgard.core.collections.list.sort

import io.kotest.assertions.throwables.shouldNotThrow
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class ListSortValidatorTest :
  DescribeSpec({

    describe("validateListIsSorted") {
      it("should not throw for empty list") {
        shouldNotThrow<IllegalArgumentException> {
          ListSortValidator.validateListIsSorted(emptyList<Int>()) { it }
        }
      }

      it("should not throw for single element list") {
        shouldNotThrow<IllegalArgumentException> {
          ListSortValidator.validateListIsSorted(listOf(42)) { it }
        }
      }

      it("should not throw for sorted list of integers") {
        shouldNotThrow<IllegalArgumentException> {
          ListSortValidator.validateListIsSorted(listOf(1, 2, 3, 4, 5)) { it }
        }
      }

      it("should not throw for sorted list with duplicates") {
        shouldNotThrow<IllegalArgumentException> {
          ListSortValidator.validateListIsSorted(listOf(1, 2, 2, 3, 3, 3, 4)) { it }
        }
      }

      it("should not throw for list with all identical elements") {
        shouldNotThrow<IllegalArgumentException> {
          ListSortValidator.validateListIsSorted(listOf(5, 5, 5, 5)) { it }
        }
      }

      it("should not throw for sorted list of strings") {
        shouldNotThrow<IllegalArgumentException> {
          ListSortValidator.validateListIsSorted(listOf("apple", "banana", "cherry")) { it }
        }
      }

      it("should not throw for sorted list with custom key selector") {
        val items =
          listOf(
            TestItemListSortValidator(1, "z"),
            TestItemListSortValidator(2, "y"),
            TestItemListSortValidator(3, "x"),
          )
        shouldNotThrow<IllegalArgumentException> {
          ListSortValidator.validateListIsSorted(items) { it.value }
        }
      }

      it("should throw for unsorted list at beginning") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ListSortValidator.validateListIsSorted(listOf(2, 1, 3, 4)) { it }
          }
        exception.message shouldBe "List is not sorted: [2, 1, 3, 4]"
      }

      it("should throw for unsorted list in middle") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ListSortValidator.validateListIsSorted(listOf(1, 2, 4, 3, 5)) { it }
          }
        exception.message shouldBe "List is not sorted: [1, 2, 4, 3, 5]"
      }

      it("should throw for unsorted list at end") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ListSortValidator.validateListIsSorted(listOf(1, 2, 3, 5, 4)) { it }
          }
        exception.message shouldBe "List is not sorted: [1, 2, 3, 5, 4]"
      }

      it("should throw for completely reversed list") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ListSortValidator.validateListIsSorted(listOf(5, 4, 3, 2, 1)) { it }
          }
        exception.message shouldBe "List is not sorted: [5, 4, 3, 2, 1]"
      }

      it("should throw for unsorted strings") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ListSortValidator.validateListIsSorted(listOf("cherry", "apple", "banana")) { it }
          }
        exception.message shouldBe "List is not sorted: [cherry, apple, banana]"
      }

      it("should throw for custom objects with unsorted key") {
        val items =
          listOf(
            TestItemListSortValidator(3, "c"),
            TestItemListSortValidator(1, "a"),
            TestItemListSortValidator(2, "b"),
          )
        val exception =
          shouldThrow<IllegalArgumentException> {
            ListSortValidator.validateListIsSorted(items) { it.value }
          }
        exception.message shouldContain "List is not sorted"
      }

      it("should work with negative numbers") {
        shouldNotThrow<IllegalArgumentException> {
          ListSortValidator.validateListIsSorted(listOf(-5, -3, -1, 0, 2, 4)) { it }
        }
      }

      it("should throw for unsorted negative numbers") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ListSortValidator.validateListIsSorted(listOf(-1, -5, -3, 0)) { it }
          }
        exception.message shouldBe "List is not sorted: [-1, -5, -3, 0]"
      }

      it("should work with floats") {
        shouldNotThrow<IllegalArgumentException> {
          ListSortValidator.validateListIsSorted(listOf(1.1, 2.2, 3.3, 4.4)) { it }
        }
      }

      it("should throw for unsorted floats") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ListSortValidator.validateListIsSorted(listOf(1.1, 3.3, 2.2, 4.4)) { it }
          }
        exception.message shouldBe "List is not sorted: [1.1, 3.3, 2.2, 4.4]"
      }

      it("should handle edge case with two elements in wrong order") {
        val exception =
          shouldThrow<IllegalArgumentException> {
            ListSortValidator.validateListIsSorted(listOf(2, 1)) { it }
          }
        exception.message shouldBe "List is not sorted: [2, 1]"
      }

      it("should handle edge case with two elements in correct order") {
        shouldNotThrow<IllegalArgumentException> {
          ListSortValidator.validateListIsSorted(listOf(1, 2)) { it }
        }
      }

      it("should handle edge case with two identical elements") {
        shouldNotThrow<IllegalArgumentException> {
          ListSortValidator.validateListIsSorted(listOf(1, 1)) { it }
        }
      }
    }
  })

private data class TestItemListSortValidator(
  val value: Int,
  val name: String,
)
