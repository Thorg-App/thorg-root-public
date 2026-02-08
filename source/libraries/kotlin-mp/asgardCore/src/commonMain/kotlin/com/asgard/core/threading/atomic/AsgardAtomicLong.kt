package com.asgard.core.threading.atomic

import kotlinx.atomicfu.atomic

/**
 * AsgardAtomicLong - A wrapper around atomic Long operations
 * Provides thread-safe atomic operations on Long values
 */
class AsgardAtomicLong(
  initial: Long = 0L,
) {
  private val atomicValue = atomic(initial)

  /**
   * Gets the current value
   */
  fun get(): Long = atomicValue.value

  /**
   * Sets the value
   */
  fun set(newValue: Long) {
    atomicValue.value = newValue
  }

  /**
   * Atomically sets the value and returns the previous value
   */
  fun getAndSet(newValue: Long): Long = atomicValue.getAndSet(newValue)

  /**
   * Atomically increments the value and returns the new value
   */
  fun incrementAndGet(): Long = atomicValue.incrementAndGet()

  /**
   * Atomically increments the value and returns the previous value
   */
  fun getAndIncrement(): Long = atomicValue.getAndIncrement()

  /**
   * Atomically decrements the value and returns the new value
   */
  fun decrementAndGet(): Long = atomicValue.decrementAndGet()

  /**
   * Atomically decrements the value and returns the previous value
   */
  fun getAndDecrement(): Long = atomicValue.getAndDecrement()

  /**
   * Atomically adds the given delta and returns the new value
   */
  fun addAndGet(delta: Long): Long = atomicValue.addAndGet(delta)

  /**
   * Atomically adds the given delta and returns the previous value
   */
  fun getAndAdd(delta: Long): Long = atomicValue.getAndAdd(delta)

  /**
   * Atomically sets the value to the given updated value if the current value equals the expected value
   * Returns true if the update was successful
   */
  fun compareAndSet(
    expected: Long,
    new: Long,
  ): Boolean = atomicValue.compareAndSet(expected, new)

  /**
   * Returns the current value as a string
   */
  override fun toString(): String = get().toString()

  /**
   * Returns the current value as a Double
   */
  fun toDouble(): Double = get().toDouble()
}
