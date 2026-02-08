package com.asgard.core.threading.collections

import com.asgard.core.annotation.ThreadSafe
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@ThreadSafe("Uses mutex to ensure thread safety.")
class MutableSynchronizedList<T> {
  private val mutex = Mutex()
  private val list = mutableListOf<T>()

  /**
   * Adds an item to the list in a thread-safe manner.
   */
  suspend fun add(item: T) {
    mutex.withLock {
      list.add(item)
    }
  }

  suspend fun addAll(items: List<T>) {
    mutex.withLock {
      list.addAll(items)
    }
  }

  /**
   * Removes and returns the first item in the list in a thread-safe manner.
   * Throws an exception if the list is empty.
   */
  suspend fun removeFirst(): T =
    mutex.withLock {
      list.removeFirst()
    }

  /**
   * Returns whether the list is empty in a thread-safe manner.
   */
  suspend fun isEmpty(): Boolean =
    mutex.withLock {
      list.isEmpty()
    }

  suspend fun isNotEmpty(): Boolean =
    mutex.withLock {
      list.isNotEmpty()
    }

  /**
   * Returns the size of the list in a thread-safe manner.
   */
  suspend fun size(): Int =
    mutex.withLock {
      list.size
    }

  /**
   * Clears the list in a thread-safe manner.
   */
  suspend fun clear() {
    mutex.withLock {
      list.clear()
    }
  }

  suspend fun toList(): List<T> =
    mutex.withLock {
      list.toList()
    }

  suspend fun forEach(action: suspend (T) -> Unit) {
    // Create a defensive copy before iteration:
    val copy = mutex.withLock { list.toList() }

    copy.forEach { action(it) }
  }

  suspend fun toSet(): Set<T> =
    mutex.withLock {
      list.toSet()
    }

  suspend fun filter(predicate: (T) -> Boolean): List<T> =
    mutex.withLock {
      list.filter(predicate)
    }

  suspend fun first(): T =
    mutex.withLock {
      list.first()
    }

  suspend fun <R> map(transform: (T) -> R): List<R> =
    mutex.withLock {
      list.map(transform)
    }

  suspend fun any(predicate: (T) -> Boolean): Boolean =
    mutex.withLock {
      list.any(predicate)
    }
}
