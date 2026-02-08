package com.asgard.core.threading

/**
 * For IOS implementation idea refer to
 * [[ tm.doc.internal.kotlin.libs.our.mp.asgardCore.ref.AsgardAtomicInteger ]]/v3x0ub253fuoryrgnvpbzyy */
@Deprecated(
  message = "Use atomicfu library instead, which has ",
  level = DeprecationLevel.WARNING,
)
expect class AsgardAtomicInteger constructor(
  initial: Int,
) {
  fun get(): Int

  fun set(newValue: Int)

  fun getAndIncrement(): Int

  fun incrementAndGet(): Int

  fun getAndDecrement(): Int

  fun decrementAndGet(): Int

  fun addAndGet(delta: Int): Int
}
