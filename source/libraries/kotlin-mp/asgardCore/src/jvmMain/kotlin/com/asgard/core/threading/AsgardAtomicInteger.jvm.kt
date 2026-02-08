package com.asgard.core.threading

// JVM-specific implementation
actual class AsgardAtomicInteger actual constructor(
  initial: Int,
) {
  private val atomicInteger =
    java.util.concurrent.atomic
      .AtomicInteger(initial)

  actual fun get(): Int = atomicInteger.get()

  actual fun set(newValue: Int) {
    atomicInteger.set(newValue)
  }

  actual fun getAndIncrement(): Int = atomicInteger.getAndIncrement()

  actual fun incrementAndGet(): Int = atomicInteger.incrementAndGet()

  actual fun getAndDecrement(): Int = atomicInteger.getAndDecrement()

  actual fun decrementAndGet(): Int = atomicInteger.decrementAndGet()

  actual fun addAndGet(delta: Int): Int = atomicInteger.addAndGet(delta)
}
