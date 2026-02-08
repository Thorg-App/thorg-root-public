package com.asgard.core.extensions

fun <E> Collection<E>.onlyOneOrThrow(): E {
  if (size != 1) {
    throw IllegalStateException("Expected exactly one element, but found $size, in collection=[$this]")
  }

  return this.firstOrNull()!!
}

/**
 * Splits this collection into the specified number of chunks,
 * distributing elements as evenly as possible.
 *
 * If this collection is empty, an empty list is returned. If the collection size
 * is not evenly divisible by [chunks], the first few chunks will have one extra element.
 *
 * **Example Usage:**
 * ```
 * val numbers = listOf(1, 2, 3, 4, 5)
 * val chunks = numbers.splitIntoChunks(3)
 * // chunks => [[1, 2], [3, 4], [5]]
 * ```
 *
 * @param chunks The number of chunks to split this collection into. Must be greater than 0.
 * @return A list of sub-lists (each chunk). Each chunk has approximately the same size.
 *         Some of the first chunks may have one extra element if size is not divisible by [chunks].
 * @throws IllegalArgumentException If [chunks] is less than or equal to 0.
 */
fun <T> Collection<T>.splitIntoChunks(chunks: Int): List<List<T>> {
  // Validate input: the number of chunks must be positive
  require(chunks > 0) {
    "Number of chunks must be greater than 0."
  }

  if (isEmpty()) {
    return emptyList()
  }

  // Calculate each chunk's size. The first (size % chunks) chunks get
  // one extra element
  //
  // Example: size=8, chunks=3
  // baseChunkSize = 8 / 3 = 2
  // remainder = 8 % 3 = 2
  val baseChunkSize = size / chunks
  val remainder = size % chunks

  // Initialize the chunk sizes array using base chunk size
  val chunkSizes = IntArray(chunks) { baseChunkSize }

  // Distribute the remainder elements to the first few chunks
  for (i in 0 until remainder) {
    chunkSizes[i] = chunkSizes[i] + 1
  }

  val result = mutableListOf<List<T>>()
  var sourceIndex = 0

  chunkSizes.forEach { chunkSize ->
    // Note: chunkSize could be 0 if chunks > size, so some chunks may be empty
    val subList = drop(sourceIndex).take(chunkSize)
    result.add(subList)
    sourceIndex += chunkSize
  }

  return result
}

/**
 * Returns a list of values built from the elements of `this` iterable and the [other] iterable
 * with the same index, using the provided [transform] function.
 *
 * This implementation first validates that both iterables have the same number of elements
 * by converting them to lists. If the sizes differ, an [IllegalArgumentException] is thrown.
 *
 * @param other the other iterable to zip with.
 * @param transform a function that takes a pair of elements (one from each iterable)
 * and returns a transformed value.
 * @return a list of transformed values.
 * @throws IllegalArgumentException if the iterables have different sizes.
 */
fun <T, R, V> Collection<T>.safeZip(
  other: Collection<R>,
  transform: (a: T, b: R) -> V,
): List<V> {
  // Validate that both lists have the same size.
  if (this.size != other.size) {
    throw IllegalArgumentException(
      "The collections must have the same size. Got sizes: ${this.size} and ${other.size}.",
    )
  }

  // Use the standard zip since sizes are validated.
  return this.zip(other, transform)
}

fun <T> Collection<T>.firstAndOnly(predicate: (T) -> Boolean): T {
  val matchingElements = this.filter(predicate)

  if (matchingElements.size != 1) {
    throw IllegalStateException(
      "Expected exactly one element to match the predicate, but found ${matchingElements.size} elements.",
    )
  }

  return matchingElements.first()
}
