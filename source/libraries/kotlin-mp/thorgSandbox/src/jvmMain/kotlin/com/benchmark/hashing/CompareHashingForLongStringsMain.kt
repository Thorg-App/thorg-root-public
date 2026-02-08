package com.benchmark.hashing

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.util.hash.murmur3.toMurmur3Hash128Bit
import com.asgard.core.util.hash.toMd5Hash
import com.asgard.core.util.hash.toSha256
import com.asgard.testTools.benchmarker.BenchMarkerJVM
import com.asgard.testTools.reflection.getFieldsOfType
import com.google.common.hash.Hashing

/** [Md5 Murmur3 Sha256 for Long Strings](thorg://notes/g1djlu814vms8q2c1udgld5) */
@AnchorPoint("anchor_point.grJwafCjknF5M16rhfUcY7EJ.E")
suspend fun main(args: Array<String>) {
  val longString = "A".repeat(50000)

  val md5 = Hashing.md5()
  val numberOfTimes = 50000

  BenchMarkerJVM
    .benchMark(
      iterations = numberOfTimes,
      description = "sha256 for string with [${longString.length}] chars",
    ) {
      longString.toSha256()
    }.printFormattedTable()


  BenchMarkerJVM
    .benchMark(
      iterations = numberOfTimes,
      description = "toMd5Hash for string with [${longString.length}] chars",
    ) {
      md5.hashString(longString, Charsets.UTF_8).toString()
    }.printFormattedTable()

  BenchMarkerJVM
    .benchMark(
      iterations = numberOfTimes,
      description = "kotlin-murmur3 for string with [${longString.length}] chars",
    ) {
      longString.toMurmur3Hash128Bit()
    }.printFormattedTable()

  val murmurGuavaHasher = Hashing.murmur3_128()

  BenchMarkerJVM
    .benchMark(
      iterations = numberOfTimes,
      description = "guava-murmur3 for string with [${longString.length}] chars",
    ) {
      murmurGuavaHasher.hashString(longString, Charsets.UTF_8)
    }.printFormattedTable()
}
