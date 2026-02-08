package com.asgard.core.threading.collections

import com.asgard.core.annotation.ThreadSafe
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * MutableSynchronizedSet: A thread-safe mutable set that uses a mutex to ensure thread safety.
 *
 * ### On usage:
 * Note if you are going to make multiple calls to the SET in one logical function such as:
 * ```
 * mySet.clear()
 * mySet.addAll(someNewCollection)
 * ```
 * Then using this construct alone is not sufficient. You need to perform your own locking
 * around the sequence of operations if atomicity for the sequence is required.
 */
@ThreadSafe("Uses mutex to ensure thread safety.")
class MutableSynchronizedSet<E> {
  constructor(startingValues: Collection<E>) {
    this.set.addAll(startingValues)
  }

  constructor() {
  }

  private val mutex = Mutex()
  private val set = mutableSetOf<E>()

  /**
   * Adds the specified element to the set in a thread-safe manner.
   * Returns true if the element has been added, false if the element is already contained in the set.
   */
  suspend fun add(element: E): Boolean =
    mutex.withLock {
      set.add(element)
    }

  /**
   * Adds all of the elements in the specified collection to this set in a thread-safe manner.
   * Returns true if any of the specified elements was not present in the set before the operation, false otherwise.
   */
  suspend fun addAll(elements: Collection<E>): Boolean =
    mutex.withLock {
      set.addAll(elements)
    }

  /**
   * Removes the specified element from the set in a thread-safe manner.
   * Returns true if the element has been successfully removed; false if it was not present in the set.
   */
  suspend fun remove(element: E): Boolean =
    mutex.withLock {
      set.remove(element)
    }

  /**
   * Removes all of the elements of the specified collection from this set in a thread-safe manner.
   * Returns true if the set was changed as the result of the operation.
   */
  suspend fun removeAll(elements: Collection<E>): Boolean =
    mutex.withLock {
      set.removeAll(elements.toSet()) // Convert to Set for potential efficiency in removeAll
    }

  /**
   * Retains only the elements in this set that are contained in the specified collection in a thread-safe manner.
   * Returns true if the set was changed as the result of the operation.
   */
  suspend fun retainAll(elements: Collection<E>): Boolean =
    mutex.withLock {
      set.retainAll(elements.toSet()) // Convert to Set for potential efficiency
    }

  /**
   * Checks if the set contains the given element in a thread-safe manner.
   */
  suspend fun contains(element: E): Boolean =
    mutex.withLock {
      set.contains(element)
    }

  /**
   * Checks if the set contains all elements in the specified collection in a thread-safe manner.
   */
  suspend fun containsAll(elements: Collection<E>): Boolean =
    mutex.withLock {
      set.containsAll(elements)
    }

  /**
   * Returns the size of the set in a thread-safe manner.
   */
  suspend fun size(): Int =
    mutex.withLock {
      set.size
    }

  /**
   * Returns true if the set contains no elements in a thread-safe manner.
   */
  suspend fun isEmpty(): Boolean =
    mutex.withLock {
      set.isEmpty()
    }

  /**
   * Removes all elements from the set in a thread-safe manner.
   */
  suspend fun clear() {
    mutex.withLock {
      set.clear()
    }
  }

  /**
   * Returns an immutable snapshot of the set's elements as a List in a thread-safe manner.
   */
  suspend fun toList(): List<E> =
    mutex.withLock {
      set.toList()
    }

  /**
   * Returns an immutable snapshot of the set's elements as a Set in a thread-safe manner.
   */
  suspend fun toSet(): Set<E> =
    mutex.withLock {
      set.toSet()
    }
}
