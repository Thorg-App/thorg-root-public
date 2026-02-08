package com.asgard.core.collections.list.sort

/** To be used with lists that are already sorted to merge them. */
object MergeSorted {
  /**
   * Merges two sorted lists into a single sorted list using the provided key selector.
   *
   *
   * @param list1 First sorted list
   * @param list2 Second sorted list
   * @param keySelector Function to extract the comparable key from each element,
   *                    Must NOT return null
   * @return New list containing all elements from both input lists in sorted order
   */
  fun <T, R : Comparable<R>> mergeSorted(
    list1: List<T>,
    list2: List<T>,
    keySelector: (T) -> R,
    shouldValidateInputListsAreSorted: Boolean,
  ): List<T> {
    if (shouldValidateInputListsAreSorted) {
      ListSortValidator.validateListIsSorted(list1, keySelector)
      ListSortValidator.validateListIsSorted(list2, keySelector)
    }

    return mergeSortedImpl(list1, list2, keySelector)
  }

  /**
   * Merges multiple sorted lists into a single sorted list
   */
  fun <T, R : Comparable<R>> mergeSorted(
    lists: List<List<T>>,
    keySelector: (T) -> R,
    shouldValidateInputListsAreSorted: Boolean,
  ): List<T> {
    if (shouldValidateInputListsAreSorted) {
      lists.forEach {
        ListSortValidator.validateListIsSorted(it, keySelector)
      }
    }

    return mergeSortedImpl(lists, keySelector)
  }

  private fun <R : Comparable<R>, T> mergeSortedImpl(
    lists: List<List<T>>,
    keySelector: (T) -> R,
  ): List<T> =
    when {
      lists.isEmpty() -> {
        emptyList()
      }

      lists.size == 1 -> {
        lists[0]
      }

      lists.size == 2 -> {
        mergeSorted(
          lists[0],
          lists[1],
          keySelector,
          // We can skip validation here since we already validated the lists
          false,
        )
      }

      else -> {
        // Divide and conquer approach for multiple lists
        val mid = lists.size / 2

        // Recursively sort the left and right halves
        //
        // subList [fromIndex:inclusive, toIndex:exclusive]
        val left = mergeSortedImpl(lists.subList(0, mid), keySelector)
        val right = mergeSortedImpl(lists.subList(mid, lists.size), keySelector)

        mergeSortedImpl(
          left,
          right,
          keySelector,
        )
      }
    }

  private fun <T, R : Comparable<R>> mergeSortedImpl(
    list1: List<T>,
    list2: List<T>,
    keySelector: (T) -> R,
  ): List<T> {
    val merged = ArrayList<T>(list1.size + list2.size)

    var i = 0
    var j = 0

    // Merge while both lists have elements
    while (i < list1.size && j < list2.size) {
      val key1 = keySelector(list1[i])
      val key2 = keySelector(list2[j])

      if (key1 <= key2) {
        merged.add(list1[i])
        i++
      } else {
        merged.add(list2[j])
        j++
      }
    }

    // Add remaining elements from list1
    while (i < list1.size) {
      merged.add(list1[i])
      i++
    }

    // Add remaining elements from list2
    while (j < list2.size) {
      merged.add(list2[j])
      j++
    }

    return merged
  }
}
