package com.asgard.core.collections.list.sort

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private data class TestItemMergeSort(
  val value: Int,
  val name: String,
)

class MergeSortedTest :
  DescribeSpec({

    describe("mergeSorted with two lists") {
      it("should merge two empty lists") {
        val result =
          MergeSorted.mergeSorted(
            emptyList<Int>(),
            emptyList<Int>(),
            { it },
            shouldValidateInputListsAreSorted = true,
          )
        result shouldBe emptyList()
      }

      it("should merge empty list with non-empty list") {
        val list1 = emptyList<Int>()
        val list2 = listOf(1, 3, 5)

        val result = MergeSorted.mergeSorted(list1, list2, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 3, 5)
      }

      it("should merge non-empty list with empty list") {
        val list1 = listOf(2, 4, 6)
        val list2 = emptyList<Int>()

        val result = MergeSorted.mergeSorted(list1, list2, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(2, 4, 6)
      }

      it("should merge two sorted lists with no overlap") {
        val list1 = listOf(1, 3, 5)
        val list2 = listOf(2, 4, 6)

        val result = MergeSorted.mergeSorted(list1, list2, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 2, 3, 4, 5, 6)
      }

      it("should merge two sorted lists with overlap") {
        val list1 = listOf(1, 3, 5, 7)
        val list2 = listOf(3, 4, 5, 8)

        val result = MergeSorted.mergeSorted(list1, list2, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 3, 3, 4, 5, 5, 7, 8)
      }

      it("should merge lists where all elements of first list are smaller") {
        val list1 = listOf(1, 2, 3)
        val list2 = listOf(4, 5, 6)

        val result = MergeSorted.mergeSorted(list1, list2, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 2, 3, 4, 5, 6)
      }

      it("should merge lists where all elements of second list are smaller") {
        val list1 = listOf(4, 5, 6)
        val list2 = listOf(1, 2, 3)

        val result = MergeSorted.mergeSorted(list1, list2, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 2, 3, 4, 5, 6)
      }

      it("should merge identical lists") {
        val list1 = listOf(1, 3, 5)
        val list2 = listOf(1, 3, 5)

        val result = MergeSorted.mergeSorted(list1, list2, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 1, 3, 3, 5, 5)
      }

      it("should merge single element lists") {
        val list1 = listOf(2)
        val list2 = listOf(1)

        val result = MergeSorted.mergeSorted(list1, list2, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 2)
      }

      it("should work with custom key selector") {
        val list1 = listOf(TestItemMergeSort(1, "a"), TestItemMergeSort(3, "c"))
        val list2 = listOf(TestItemMergeSort(2, "b"), TestItemMergeSort(4, "d"))

        val result = MergeSorted.mergeSorted(list1, list2, { it.value }, shouldValidateInputListsAreSorted = true)
        result shouldBe
          listOf(
            TestItemMergeSort(1, "a"),
            TestItemMergeSort(2, "b"),
            TestItemMergeSort(3, "c"),
            TestItemMergeSort(4, "d"),
          )
      }

      it("should throw exception when first list is not sorted and validation is enabled") {
        val list1 = listOf(3, 1, 5) // Not sorted
        val list2 = listOf(2, 4, 6)

        shouldThrow<IllegalArgumentException> {
          MergeSorted.mergeSorted(list1, list2, { it }, shouldValidateInputListsAreSorted = true)
        }
      }

      it("should throw exception when second list is not sorted and validation is enabled") {
        val list1 = listOf(1, 3, 5)
        val list2 = listOf(6, 2, 4) // Not sorted

        shouldThrow<IllegalArgumentException> {
          MergeSorted.mergeSorted(list1, list2, { it }, shouldValidateInputListsAreSorted = true)
        }
      }

      it("should not throw exception when lists are not sorted but validation is disabled") {
        val list1 = listOf(3, 1, 5) // Not sorted
        val list2 = listOf(6, 2, 4) // Not sorted

        val result =
          MergeSorted.mergeSorted(
            list1,
            list2,
            { it },
            shouldValidateInputListsAreSorted = false,
          )
      }
    }

    describe("mergeSorted with multiple lists") {
      it("should handle empty list of lists") {
        val result =
          MergeSorted.mergeSorted(
            emptyList<List<Int>>(),
            { it },
            shouldValidateInputListsAreSorted = true,
          )
        result shouldBe emptyList()
      }

      it("should handle single list") {
        val lists = listOf(listOf(1, 3, 5))
        val result = MergeSorted.mergeSorted(lists, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 3, 5)
      }

      it("should handle two lists") {
        val lists =
          listOf(
            listOf(1, 5, 9),
            listOf(2, 6, 10),
          )
        val result = MergeSorted.mergeSorted(lists, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 2, 5, 6, 9, 10)
      }

      it("should handle three lists") {
        val lists =
          listOf(
            listOf(1, 7, 13),
            listOf(2, 8, 14),
            listOf(3, 9, 15, 20, 25),
          )
        val result = MergeSorted.mergeSorted(lists, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 2, 3, 7, 8, 9, 13, 14, 15, 20, 25)
      }

      it("should handle four lists") {
        val lists =
          listOf(
            listOf(1, 9),
            listOf(2, 10),
            listOf(3, 11),
            listOf(4, 12),
          )
        val result = MergeSorted.mergeSorted(lists, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 2, 3, 4, 9, 10, 11, 12)
      }

      it("should handle lists with different sizes") {
        val lists =
          listOf(
            listOf(1),
            listOf(2, 6, 10, 14),
            listOf(3, 7),
            emptyList<Int>(),
          )
        val result = MergeSorted.mergeSorted(lists, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe listOf(1, 2, 3, 6, 7, 10, 14)
      }

      it("should handle all empty lists") {
        val lists =
          listOf(
            emptyList<Int>(),
            emptyList<Int>(),
            emptyList<Int>(),
          )
        val result = MergeSorted.mergeSorted(lists, { it }, shouldValidateInputListsAreSorted = true)
        result shouldBe emptyList()
      }

      it("should work with custom objects and key selector") {
        val lists =
          listOf(
            listOf(TestItemMergeSort(1, "a"), TestItemMergeSort(5, "e")),
            listOf(TestItemMergeSort(2, "b"), TestItemMergeSort(6, "f")),
            listOf(TestItemMergeSort(3, "c"), TestItemMergeSort(7, "g")),
          )
        val result = MergeSorted.mergeSorted(lists, { it.value }, shouldValidateInputListsAreSorted = true)
        result shouldBe
          listOf(
            TestItemMergeSort(1, "a"),
            TestItemMergeSort(2, "b"),
            TestItemMergeSort(3, "c"),
            TestItemMergeSort(5, "e"),
            TestItemMergeSort(6, "f"),
            TestItemMergeSort(7, "g"),
          )
      }

      it("should throw exception when one of the lists is not sorted and validation is enabled") {
        val lists =
          listOf(
            listOf(1, 3, 5),
            listOf(4, 2, 6), // Not sorted
            listOf(7, 8, 9),
          )

        shouldThrow<IllegalArgumentException> {
          MergeSorted.mergeSorted(lists, { it }, shouldValidateInputListsAreSorted = true)
        }
      }
    }
  })
