package com.asgard.core.threading.atomic

import com.asgard.core.annotation.AnchorPoint
import kotlinx.atomicfu.AtomicRef
import kotlinx.atomicfu.atomic

/**
 * [AsgardAtomicReference](thorg://notes/czpyllg6si7wsngzqqgfg01)
 *
 * AsgardAtomicReference - A wrapper around atomic reference operations
 * Provides thread-safe atomic operations on reference values
 *
 * Use this when you wanted to make something Volatile, but need to
 * put something in kotlin MP common code.
 *
 * @param T The type of the referenced value
 * @param initial The initial value (can be null for nullable types)
 */
@AnchorPoint("anchor_point.M9M5xuozeSiblQRWyxj56qM5")
class AsgardAtomicReference<T>(
  initial: T,
) {
  private val atomicValue: AtomicRef<T> = atomic(initial)

  /**
   * Gets the current value
   */
  fun get(): T = atomicValue.value

  /**
   * Sets the value
   */
  fun set(newValue: T) {
    atomicValue.value = newValue
  }

  /**
   * Atomically sets the value and returns the previous value
   */
  fun getAndSet(newValue: T): T = atomicValue.getAndSet(newValue)

  /**
   * Atomically sets the value to the given updated value if the current value equals the expected value
   * Returns true if the update was successful
   */
  fun compareAndSet(
    expected: T,
    new: T,
  ): Boolean = atomicValue.compareAndSet(expected, new)

  /**
   * Atomically updates the value using the provided update function
   * Returns the previous value
   */
  fun getAndUpdate(updateFunction: (T) -> T): T {
    while (true) {
      val current = get()
      val new = updateFunction(current)
      if (compareAndSet(current, new)) {
        return current
      }
    }
  }

  /**
   * Atomically updates the value using the provided update function
   * Returns the new value
   */
  fun updateAndGet(updateFunction: (T) -> T): T {
    while (true) {
      val current = get()
      val new = updateFunction(current)
      if (compareAndSet(current, new)) {
        return new
      }
    }
  }

  /**
   * Returns the string representation of the current value
   */
  override fun toString(): String = get().toString()

  /**
   * Property-style access to the value
   */
  var value: T
    get() = get()
    set(newValue) = set(newValue)
}
