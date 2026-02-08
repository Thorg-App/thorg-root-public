package com.asgard.core.file.hashing

import com.asgard.core.file.File
import com.asgard.core.util.hash.data.Hash128

/**
 * Provides a contract for hashing a file.
 *
 * Also note if you will be introducing a cryptographic hash implementation
 * (like MD5, SHA256) then you should add another layer to the interface to make
 * it explicit that implementation of that interface is a cryptographic hash.
 * As this interface can be implemented by non-cryptographic hashers as well.
 */
interface FileHasher128Bit {
  /**
   * Hash the contents of a file, returning a hash hex string.
   *
   * @param file The file to hash.
   * @return Hash as a hex string.
   *
   * @throws IllegalArgumentException If the file is not found or is inaccessible.
   */
  fun hashFileContents(file: File): Hash128
}
