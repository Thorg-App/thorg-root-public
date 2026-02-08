package com.asgard.core.extensions

/**
 * Splits this list into two parts at the given [index].
 *
 * (1,2,3).split(1) => (1), (2,3)
 * (1,2,3).split(0) => (), (1,2,3)
 *
 * @param index position at which to split; must be in 0..size
 * @return a [SplitAtResult] with elements before and after the split
 * @throws IllegalArgumentException if index is out of bounds
 */
fun <T> List<T>.splitAt(index: Int): SplitAtResult<T> {
  require(index in 0..size) {
    "index must be between 0 and $size (inclusive), was $index."
  }
  val before = take(index)
  val after = drop(index)
  return SplitAtResult(before = before, after = after)
}

/**
 * Result of splitting a list at a given index.
 *
 * @param before elements before the split point
 * @param after  elements from the split point onward
 */
data class SplitAtResult<T>(
  val before: List<T>,
  val after: List<T>,
)

fun <T> List<T>.addIfNotNull(element: T?): List<T> =
  if (element != null) {
    this + element
  } else {
    this
  }
