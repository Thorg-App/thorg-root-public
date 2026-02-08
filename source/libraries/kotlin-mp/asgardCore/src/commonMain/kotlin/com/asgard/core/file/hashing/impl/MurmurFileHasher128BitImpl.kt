package com.asgard.core.file.hashing.impl

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.file.File
import com.asgard.core.file.hashing.FileHasher128Bit
import com.asgard.core.util.hash.data.Hash128
import com.asgard.core.util.hash.murmur3.Murmur3StringHasher128Bit

/**
 * Hashes file contents using Murmur3 128 (64-bit x2),
 * returning a 128-bit hash as a hex string.
 *
 * Why murmur3? -> [Murmur3](thorg://notes/cjnizfiokf2pgff7j904cqc)
 *
 * @property seed Optional seed for the Murmur3 hashing algorithm.
 */
@ThreadSafe("Is thread safe as it doesn't have any shared mutable state.")
class MurmurFileHasher128BitImpl(
  private val seed: UInt = 0U,
) : FileHasher128Bit {
  private val hasher = Murmur3StringHasher128Bit(seed)

  override fun hashFileContents(file: File): Hash128 {
    val text =
      file
        .verifyExists()
        .readText()

    return hasher.hashString(text)
  }
}
