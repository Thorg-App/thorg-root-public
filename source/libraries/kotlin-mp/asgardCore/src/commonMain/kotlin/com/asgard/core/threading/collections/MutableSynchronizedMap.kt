package com.asgard.core.threading.collections

import com.asgard.core.annotation.ThreadSafe
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * MutableSynchronizedMap: A thread-safe mutable map that uses a mutex to ensure thread safety.
 *
 * ### On usage:
 * Note if are going to making multiple calls to the MAP in one logical function such as:
 * ```
 * fileToNoteMap.clear()
 * fileToNoteMap.putAll(notes.associateBy { it.fullFilePath!! })
 * ```
 * Then using this construct is not enough. And you need to perform your own locking
 * around the sequence of operations if atomicity across them is required.
 *
 * This version includes a `compute` method for atomic read-modify-write operations.
 */
@ThreadSafe("Uses mutex to ensure thread safety for individual operations.")
class MutableSynchronizedMap<K, V> constructor() {
  private val mutex = Mutex()
  private val map = mutableMapOf<K, V>()

  companion object {}

  constructor(map: Map<K, V>) : this() {
    this.map.putAll(map)
  }

  /**
   * Adds or updates an entry in the map in a thread-safe manner.
   */
  suspend fun put(
    key: K,
    value: V,
  ) {
    mutex.withLock {
      map[key] = value
    }
  }

  /**
   * Adds all entries from the given map in a thread-safe manner.
   * */
  suspend fun putAll(fromMap: Map<K, V>) {
    mutex.withLock {
      this.map.putAll(fromMap)
    }
  }

  /** Removes an entry from the map by key in a thread-safe manner. Returns the removed value, or null. */
  suspend fun remove(key: K): V? =
    mutex.withLock {
      map.remove(key)
    }

  /** Returns the value associated with the key, or null, in a thread-safe manner. */
  suspend fun get(key: K): V? =
    mutex.withLock {
      map[key]
    }

  /** Checks if the map contains the given key in a thread-safe manner. */
  suspend fun containsKey(key: K?): Boolean =
    mutex.withLock {
      // Standard map behavior: containsKey(null) depends on map implementation,
      // but generally false for HashMap unless explicitly supported. Assume false.
      if (key == null) {
        false
      } else {
        map.containsKey(key)
      }
    }

  /** Returns the size of the map in a thread-safe manner. */
  suspend fun size(): Int =
    mutex.withLock {
      map.size
    }

  /** Clears all entries in the map in a thread-safe manner. */
  suspend fun clear() {
    mutex.withLock {
      map.clear()
    }
  }

  /** Returns a snapshot of all keys in the map in a thread-safe manner. */
  suspend fun keys(): Set<K> =
    mutex.withLock {
      map.keys.toSet() // Return a copy
    }

  /** Returns a snapshot of all values in the map in a thread-safe manner. */
  suspend fun values(): List<V> =
    mutex.withLock {
      map.values.toList() // Return a copy
    }

  /** Returns a snapshot of all entries as a list of pairs in a thread-safe manner. */
  suspend fun entries(): List<Pair<K, V>> =
    mutex.withLock {
      map.entries.map { it.toPair() } // Return copies
    }

  /**
   * Performs the given action for each entry; The items are retrieved as snapshot
   * within the lock and then the snapshot is processed outside the lock. */
  suspend fun forEach(action: suspend (K, V) -> Unit) {
    // Get entries first to avoid holding lock during potentially long action
    val entriesSnapshot = mutex.withLock { map.entries.map { it.toPair() } }
    // Execute actions outside the lock using the snapshot
    entriesSnapshot.forEach { (key, value) -> action(key, value) }
    // Note: If action *needs* to be within the lock (e.g., it modifies the map via other methods),
    // this approach needs reconsideration. For read-only or external actions, it's safer.
    // Let's assume the action is external for now based on common usage.
  }

  /** Sets the value for the key and returns the value; equivalent to put but returns value. */
  suspend fun set(
    key: K,
    value: V,
  ): V =
    mutex.withLock {
      map[key] = value
      value
    }

  /** Removes all specified keys from the map in a thread-safe manner. */
  suspend fun removeAll(keys: List<K>) {
    mutex.withLock {
      keys.forEach { map.remove(it) }
    }
  }

  /** Puts all entries from the list of pairs in a thread-safe manner. */
  suspend fun putAll(pairs: List<Pair<K, V>>) {
    mutex.withLock {
      map.putAll(pairs)
    }
  }

  /** Gets the value for the key, or computes and puts the default value if the key is absent. */
  suspend fun getOrPut(
    key: K,
    defaultValue: () -> V,
  ): V =
    mutex.withLock {
      // Note: defaultValue lambda is executed within the lock if needed
      map.getOrPut(key, defaultValue)
    }

  /** Returns a snapshot copy of the underlying map. */
  suspend fun toMap(): Map<K, V> =
    mutex.withLock {
      map.toMap()
    }

  /**
   * Atomically computes a new value for the given key based on the existing value (or null).
   * The remappingFunction is executed within the lock.
   * If the remappingFunction returns null, the mapping for the key is removed.
   * @param key The key to compute the value for.
   * @param remappingFunction A function that takes the key and current value (or null) and returns the new value (or null to remove).
   * @return The new value associated with the key, or null if it was removed.
   */
  suspend fun compute(
    key: K,
    remappingFunction: (key: K, value: V?) -> V?,
  ): V? =
    mutex.withLock {
      val oldValue = map[key]
      val newValue = remappingFunction(key, oldValue)
      if (newValue != null) {
        map[key] = newValue
      } else {
        // If the function returns null, remove the mapping
        map.remove(key)
      }
      newValue // Return the computed/new value
    }

  override fun toString(): String =
    runBlocking {
      mutex.withLock {
        map.toString()
      }
    }
}
