package com.asgard.testTools.extensionMethods

import com.asgard.core.util.verify

/**
 * Returns a best-effort uniform sample from the collection.
 *
 * The returned sample always includes the first and last elements.
 * If [sampleCount] is greater than or equal to the collection size,
 * the entire collection is returned.
 *
 * @param sampleCount The number of elements to sample; must be positive.
 * @return A list containing the sampled elements.
 * @throws IllegalArgumentException if [sampleCount] is not positive.
 */
fun <T> Collection<T>.sample(sampleCount: Int = 10): List<T> {
  // Validate input: sampleCount must be positive.
  if (sampleCount <= 0) throw IllegalArgumentException("sampleCount must be positive")

  if (this.isEmpty()) return emptyList()

  // If requested sample count exceeds or equals collection size, return the whole collection.
  if (sampleCount >= this.size) return this.toList()

  // Special case: if sampleCount is 1, return only the first element.
  if (sampleCount == 1) return listOf(this.first())

  // Convert to list for random access.
  val list = this.toList()

  // NOTE: I haven't fully grasped the math here on the part why the first and last
  // element are guaranteed to be included in the sample with this math. The tests work though
  // and this is for test method, so I am moving forward for now.

  // Calculate the step between sampled indices.
  // 'step' tells us how far apart to pick elements so that the first and last are included.
  // For example, if the list has 10 elements and we want 5 samples, the step is:
  // (10 - 1) / (5 - 1) = 9 / 4 = 2.25
  // Multiplying each sample index by 2.25 (and truncating the result) gives us indices: 0, 2, 4, 6, 9.
  val step = (list.size - 1).toDouble() / (sampleCount - 1)

  // Create the sampled list by calculating the index for each sample position.
  val result =
    (0 until sampleCount).map { i ->
      // Multiply the sample position by the step and convert to an integer index.
      list[(i * step).toInt()]
    }

  verifyFirstAndLastMatch(result, list)

  return result
}

private fun <T> verifyFirstAndLastMatch(
  result: List<T>,
  list: List<T>,
) {
  // Verify first and last match
  verify(
    result.first() == list.first(),
    "First element of sample does not match first element of collection",
  )
  verify(
    result.last() == list.last(),
    "Last element of sample does not match last element of collection",
  )
}

fun <T> Iterable<T>.singleOrThrowWithMessage(
  predicate: (T) -> Boolean,
  lazyMessage: () -> String,
): T {
  val filtered = this.filter(predicate)

  if (filtered.size != 1) {
    throw IllegalStateException(lazyMessage() + " - found [${filtered.size}] elements")
  }

  return filtered.first()
}
