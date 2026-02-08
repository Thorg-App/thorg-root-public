package com.asgard.core.threading.collections

import com.asgard.core.annotation.NotThreadSafe
import com.asgard.core.annotation.ThreadSafe
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Thread-safe mutable map where each key maps to a list of values.
 *
 * This class handles locking and delegates snapshot and mutation operations
 * to the unsynchronized implementation.
 */
@ThreadSafe("Uses mutex to ensure thread safety for operations on the map.")
class MutableSynchronizedMapToList<K, V> {
  // Mutex to protect access to the unsynchronized implementation.
  private val mutex = Mutex()

  // Unsynchronized implementation of map from key to mutable list of values.
  private val unsynchronizedImpl = MutableSynchronizedMapToListUnsynchronized<K, V>()

  /** Returns the number of keys in the map. */
  suspend fun size() =
    mutex.withLock {
      unsynchronizedImpl.size()
    }

  /** Returns a snapshot copy of all values (each list is immutable). */
  suspend fun values(): Collection<List<V>> =
    mutex.withLock {
      unsynchronizedImpl.valuesSnapshot()
    }

  /**
   * Adds the given [value] to the list associated with [key].
   * If no list exists for the [key], a new list is created.
   */
  suspend fun addToList(
    key: K,
    value: V,
  ) = mutex.withLock {
    unsynchronizedImpl.addToList(key, value)
  }

  /**
   * Retrieves an immutable snapshot of the list associated with [key],
   * or null if the key is not present.
   */
  suspend fun get(key: K): List<V>? =
    mutex.withLock {
      unsynchronizedImpl.getSnapshot(key)
    }

  /**
   * Removes the entry for [key] from the map.
   * Returns the removed list (as an immutable snapshot), or null if the key did not exist.
   */
  suspend fun removeKey(key: K): List<V>? =
    mutex.withLock {
      unsynchronizedImpl.removeKey(key)
    }

  /** Clears all entries in the map. */
  suspend fun clear() =
    mutex.withLock {
      unsynchronizedImpl.clear()
    }
}

/**
 * Unsynchronized internal implementation of a map from keys to mutable lists of values.
 *
 * This class handles all list copying/snapshot operations so that its methods
 * always return immutable data.
 */
@NotThreadSafe("Private class; access only via MutableSynchronizedMapToList with proper locking.")
private class MutableSynchronizedMapToListUnsynchronized<K, V> {
  // Internal mutable map.
  private val map: MutableMap<K, MutableList<V>> = mutableMapOf()

  /**
   * Adds [value] to the list at [key]. If the key doesn't exist, creates a new list.
   */
  fun addToList(
    key: K,
    value: V,
  ) {
    map.getOrPut(key) { mutableListOf() }.add(value)
  }

  /** Clears the internal map. */
  fun clear() {
    map.clear()
  }

  /** Returns the number of keys in the map. */
  fun size() = map.size

  /**
   * Returns a snapshot copy of all the values.
   * Each mutable list is converted to an immutable copy.
   */
  fun valuesSnapshot(): Collection<List<V>> = map.values.map { it.toList() }.toList()

  /**
   * Returns an immutable snapshot of the list for [key], or null if the key is absent.
   */
  fun getSnapshot(key: K): List<V>? = map[key]?.toList()

  /**
   * Removes and returns an immutable snapshot of the list for [key],
   * or null if the key did not exist.
   */
  fun removeKey(key: K): List<V>? = map.remove(key)?.toList()
}
