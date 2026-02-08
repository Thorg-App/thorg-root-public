package com.asgard.core.util.hash.murmur3

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.file.hashing.fork.com_goncalossilva_murmurhash.MurmurHash3
import com.asgard.core.util.hash.data.Hash128
import com.asgard.core.util.verify

class Murmur3StringHasher128Bit(
  private val seed: UInt = 0U,
) {
  @ThreadSafe("Is thread safe as it doesn't have any shared mutable state.")
  private val murmurHash3 = MurmurHash3(seed)

  fun hashString(text: String): Hash128 {
    val contentBytes = text.encodeToByteArray()

    // Use hash128x64 instead of hash128x86 as we expect the majority of users
    // going forward to have 64-bit OS systems. hash128x64 on 32-bit system
    // is still expected to work but with a performance penalty.
    val hash128 = murmurHash3.hash128x64(contentBytes)

    verify(hash128.size == 2) {
      MessageWithValues(
        "Expected 128-bit hash to have 2 parts, but got ${hash128.size}.",
      )
    }

    return Hash128(
      hash128[0],
      hash128[1],
    )
  }
}
