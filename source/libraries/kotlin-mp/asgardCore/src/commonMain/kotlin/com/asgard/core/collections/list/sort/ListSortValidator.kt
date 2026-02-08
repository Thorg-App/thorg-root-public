package com.asgard.core.collections.list.sort

object ListSortValidator {
  fun <T, R : Comparable<R>> validateListIsSorted(
    list2: List<T>,
    keySelector: (T) -> R,
  ) {
    if (list2.isEmpty()) return

    var previousKey: R? = null

    for (item in list2) {
      val currentKey = keySelector(item)

      if (previousKey != null && currentKey < previousKey) {
        throw IllegalArgumentException("List is not sorted: $list2")
      }

      previousKey = currentKey
    }
  }
}
