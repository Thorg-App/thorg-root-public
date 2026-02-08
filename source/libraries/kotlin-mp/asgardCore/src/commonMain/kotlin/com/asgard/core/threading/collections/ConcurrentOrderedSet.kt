package com.asgard.core.threading.collections

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.ThreadSafe

/**
 * [ConcurrentOrderedSet](thorg://notes/s939amxjysfsex0hrxrq15n)
 *
 * A thread-safe ordered set that maintains elements in sorted order.
 *
 * ⚠️ Warning: Equality (and deduplication) is determined by `compareTo()` NOT `equals()/hashCode()`. ⚠️
 *
 * ## Characteristics:
 * - **Concurrent**: Thread-safe for all operations
 * - **Ordered**: Elements maintained in sorted order according to their natural ordering or provided comparator
 * - **Set**: No duplicate elements (uniqueness determined by compareTo, not equals/hashCode)
 *
 * ## Important Notes:
 * - Element equality is determined by `compareTo() == 0`, NOT `equals()/hashCode()`
 * - All operations are atomic and thread-safe
 * - Range queries return consistent snapshots even during concurrent modifications
 *
 * @param T Element type that must be comparable
 */
@AnchorPoint("anchor_point.ZTWRkxDD54C5tfRg7QKSTLeh")
@ThreadSafe("Thread safe with caveats, see API documentation.")
interface ConcurrentOrderedSet<T : Comparable<T>> {
  fun sizeNonConstantTime(): Int

  fun getAllBefore(thresholdExclusive: T): Set<T> // Just read, don't remove

  /**
   * Read and remove.
   *
   * 👯‍♀️ Duplicates: If multiple readers are calling extraction functions in parallel extractAllBefore
   *    CAN/WILL produce duplicates. If single reader/remover THEN no expected duplicates.
   *  */
  fun extractAllBefore(thresholdExclusive: T): List<T>

  /**
   * Extracts and removes elements from the beginning of the set while the predicate is true.
   *
   * 👯‍♀️ Duplicates: If multiple readers are calling extraction functions in parallel,
   *    CAN/WILL produce duplicates. If single reader/remover THEN no expected duplicates.
   *
   * @param predicate Condition to test each element. Extraction continues while true.
   *                  Must NOT throw. Predicate that throws can lead to data loss.
   * @return List of elements that were removed, in sorted order
   */
  fun extractWhileConditionIsMetFromStart(predicate: (T) -> Boolean): List<T>

  /**
   * Adds element if it's NOT already present.
   *
   * ⚠️ Warning: Deduplication is determined by `compareTo()` NOT `equals()/hashCode()`. ⚠️
   * */
  fun add(element: T): Boolean

  /**
   * Adds elements if they are NOT already present.
   *
   * ⚠️ Warning: Deduplication is determined by `compareTo()` NOT `equals()/hashCode()`. ⚠️
   * */
  fun addAll(elements: Collection<T>): Boolean

  fun remove(element: T): Boolean

  fun removeAll(elements: Collection<T>): Boolean

  fun first(): T?

  fun last(): T?

  fun clear()

  fun isEmpty(): Boolean

  fun allSorted(): List<T>
}

/**
 * Returns [ConcurrentOrderedSet] implementation for your platform.
 *
 * ⚠️ Warning: Equality (and deduplication) of [ConcurrentOrderedSet] is determined
 *    by `compareTo()` NOT `equals()/hashCode()`. ⚠️
 *
 * @comparator Use [naturalOrder] if you are happy with natural order sorting for your [Comparable].
 * */
expect fun <T : Comparable<T>> concurrentOrderedSet(comparator: Comparator<T>): ConcurrentOrderedSet<T>
