package com.asgard.core.util.hash.murmur3

import com.asgard.core.util.hash.data.Hash128

private var murmurHasher: Murmur3StringHasher128Bit? = null

/**
 * Non-Cryptographic Murmur3 128-bit hash function.
 *
 * According to claude 4.0 Opus for billion of hashes collision chance
 * is "1.47 × 10^-21" ("Essentially zero")
 * */
fun String.toMurmur3Hash128Bit(): Hash128 {
  if (murmurHasher == null) {
    murmurHasher = Murmur3StringHasher128Bit()
  }

  return murmurHasher!!.hashString(this)
}
