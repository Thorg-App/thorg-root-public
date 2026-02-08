package com.asgard.core.util.hash

import java.security.MessageDigest

/** Tested in common test file. */
actual fun String.toSha256(): String {
    /*
    Getting an instance of MessageDigest that uses SHA-256

    Note MessageDigest are not thread safe according to GPT.
    Hence, we need to be careful if we decide to cache it.

    Running a benchmark on getting an instance of MessageDigest that
    uses SHA-256, appears to be very fast. For now going to keep it simple
    and not do any caching of the instance, Since it requires making it
    thread safe (note: we can consider using ThreadLocal usage here later).

    # Benchmark Performed:
    fun main(args: Array<String>) {
       println(BenchMarkerJVM.benchMark {
           MessageDigest.getInstance("SHA-256")
       })
    }
    - Min : 1 microSec,
    - P50: 1 microSec,
    - P90: 2 microSec,
    - P95: 3 microSec,
    - P99: 10 microSec,
    - Max : 9,367 microSec,
    - Took 12,335 microSec for 1000 iterations,
     */

  val messageDigest = MessageDigest.getInstance("SHA-256")

  // Perform the hashing
  val digest = messageDigest.digest(this.toByteArray(Charsets.UTF_8))

  // Convert the byte array to a hex string
  return digest.fold("") { str, it -> str + "%02x".format(it) }
}
