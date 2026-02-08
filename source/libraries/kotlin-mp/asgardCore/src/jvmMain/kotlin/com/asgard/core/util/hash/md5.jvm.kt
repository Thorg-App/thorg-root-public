package com.asgard.core.util.hash

import java.security.MessageDigest

/** MD5 could create collisions but its very unlikely.  */
@Deprecated("Avoid MD5, use murmur3-128 for fast deduplication, use Sha-256 for cryptographic")
actual fun String.toMd5Hash(): String {
  /*
  Getting an instance of MessageDigest that uses MD5

  Note MessageDigest are not thread safe according to GPT.
  Hence, we need to be careful if we decide to cache it.
   */
  val messageDigest = MessageDigest.getInstance("MD5")

  // Perform the hashing
  val digest = messageDigest.digest(this.toByteArray(Charsets.UTF_8))

  // Convert the byte array to a hex string
  return digest.fold("") { str, it -> str + "%02x".format(it) }
}
