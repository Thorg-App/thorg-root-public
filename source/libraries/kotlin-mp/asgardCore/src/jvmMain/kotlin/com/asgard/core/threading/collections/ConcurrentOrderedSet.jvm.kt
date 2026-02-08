package com.asgard.core.threading.collections

import com.asgard.core.annotation.ThreadSafe
import java.util.concurrent.ConcurrentSkipListSet

actual fun <T : Comparable<T>> concurrentOrderedSet(comparator: Comparator<T>): ConcurrentOrderedSet<T> =
  JvmConcurrentOrderedSet(comparator)

@ThreadSafe("Uses concurrent implementations. While it's thread safe it has caveats see API doc.")
class JvmConcurrentOrderedSet<T : Comparable<T>>(
  comparator: Comparator<T>,
) : ConcurrentOrderedSet<T> {
  private val backingSet = ConcurrentSkipListSet<T>(comparator)

  override fun add(element: T) = backingSet.add(element)

  override fun addAll(elements: Collection<T>) = backingSet.addAll(elements)

  override fun remove(element: T) = backingSet.remove(element)

  @Suppress("ConvertArgumentToSet")
  override fun removeAll(elements: Collection<T>) = backingSet.removeAll(elements)

  override fun first() = backingSet.firstOrNull()

  override fun last() = backingSet.lastOrNull()

  override fun clear() = backingSet.clear()

  override fun sizeNonConstantTime() = backingSet.size

  override fun isEmpty() = backingSet.isEmpty()

  override fun allSorted(): List<T> = backingSet.toList()

  override fun getAllBefore(thresholdExclusive: T): Set<T> {
    // HeadSet returns a view of elements strictly less than threshold.
    // Create a snapshot instead of exposing internal data structure.
    return backingSet.headSet(thresholdExclusive).toSet()
  }

  /**
   * Extracts and removes all elements before the threshold.
   *
   * Uses iterator-based removal to ensure atomicity per element and avoid data loss.
   * Elements are removed one by one as they are collected, preventing race conditions
   * where new elements might be added between snapshot and bulk clear operations.
   *
   * 👯‍♀️ Duplicates: If multiple readers are calling this in parallel extractAllBefore
   *    CAN/WILL produce duplicates. If single reader/remover THEN no expected duplicates.
   *
   * The alternative method that looks simpler, using headSet is NOT safe for
   * extractAllBefore implementation.
   * ```kt
   *   val headSet = backingSet.headSet(thresholdExclusive)
   *
   *   // Snapshot.
   *   val result = headSet.toSet()
   *
   *   // If new elements are added to backingSet that are under thresholdExclusive
   *   // we will INADVERTENTLY end up removing those new elements as headSet is NOT
   *   // a snapshot, but rather a view into a backing set (it includes the changes
   *   // that are happening in the backing set).
   *   headSet.clear()
   * ```
   * @param thresholdExclusive Elements strictly less than this value will be extracted
   * @return List of elements that were removed, in sorted order
   */
  override fun extractAllBefore(thresholdExclusive: T): List<T> =
    buildList {
      val iterator = backingSet.iterator()

      while (iterator.hasNext()) {
        val element = iterator.next()

        // Stop once we reach the threshold (set is sorted)
        if (element >= thresholdExclusive) break

        // Remove via iterator - we tested parallel extractAllBefore calls and iterator
        // did NOT throw exceptions in such case. (It did end up giving duplicate data
        // from extractAllBefore which is expected).
        iterator.remove() // Another thread could have already removed this
        add(element) // We still add it to results. Documented in API, See:👯‍♀️.
      }
    }

  /**
   * Extracts and removes elements from the beginning of the set while the predicate is true.
   *
   * Uses iterator-based removal to ensure atomicity per element and avoid data loss.
   * Elements are removed one by one as they are collected, preventing race conditions
   * where new elements might be added during the extraction process.
   *
   * The iteration stops as soon as an element doesn't match the predicate.
   * Since the set is ordered, this provides a consistent extraction from the beginning.
   *
   * 👯‍♀️ Duplicates: If multiple readers are calling this in parallel,
   *    CAN/WILL produce duplicates. If single reader/remover THEN no expected duplicates.
   *
   * @param predicate Condition to test each element. Extraction continues while true.
   * @return List of elements that were removed, in sorted order
   */
  override fun extractWhileConditionIsMetFromStart(predicate: (T) -> Boolean): List<T> =
    buildList {
      val iterator = backingSet.iterator()

      while (iterator.hasNext()) {
        val element = iterator.next()

        // Stop once we encounter an element that doesn't match the predicate
        if (!predicate(element)) break

        // Remove via iterator - thread-safe removal
        iterator.remove() // Another thread could have already removed this
        add(element) // We still add it to results. Documented in API, See:👯‍♀️.
      }
    }
}
