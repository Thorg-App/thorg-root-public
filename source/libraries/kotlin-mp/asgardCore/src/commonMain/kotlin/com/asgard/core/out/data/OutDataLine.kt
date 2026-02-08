@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.data

import com.asgard.core.context.RequestId
import com.asgard.core.data.value.Val
import com.asgard.core.out.LogLevel
import com.asgard.core.out.ThreadInfo
import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.threading.collections.ConcurrentOrderedSet
import kotlin.time.Instant

data class OutDataLine(
  val sequenceMetadata: SequenceMetadata,
  /**
   * Class where the message originated from, made it into a string to allow recording
   * of classes that come from the client side. */
  val clazz: String,
  val logLevel: LogLevel,
  val message: String,
  val values: List<Val>,
  val threadInfo: ThreadInfo? = null,
  val requestId: RequestId? = null,
  /** Process ID for identifying log origin when multiple server instances run. */
  val pid: Long,
) : AsgardSerializable,
  Comparable<OutDataLine> {
  private var asJsonStringCache: String? = null

  override fun toJson(): String {
    if (asJsonStringCache == null) {
      asJsonStringCache = this.toLogLine().toJson()
    }

    return asJsonStringCache!!
  }

  val timestamp get(): Instant = this.sequenceMetadata.timestamp

  /**
   * Implementation of compareTo based on timestamps that is
   * [ConcurrentOrderedSet] friendly (2 values with the same timestamp
   * will return different compareTo based on their log sequence numbering)
   * */
  override fun compareTo(other: OutDataLine): Int {
    // We need to compare time, if they are equal then compare sequence number.
    val thisMeta = this.sequenceMetadata
    val otherMeta = other.sequenceMetadata

    val timeCompare = thisMeta.timestamp.compareTo(otherMeta.timestamp)

    return if (timeCompare != 0) {
      // If timestamps are not equal we should return timestamp compare value.
      timeCompare
    } else {
      // At this point timestamps are exactly the same (0).
      //
      // ### So why not just return 0?
      // Because some DataStructures like ConcurrentSkipListSet use 'compareTo'
      // value for equality and deduplication check rather than 'equals'. Hence,
      // we MUST not return 0 for different out-lines if we don't want out lines
      // to disappear as they get fed through that data structure.
      //
      // ### How to compare sequence numbers
      // We could try to do some  smarts to always place client messages ahead
      // of server in this case  BUT if the timestamps are the same for server
      // and client message there could have been other minor timing out of sinks
      // so we will just  keep it simple and compare any sequence number with
      // any sequence number.
      //
      // - If its 2 server sequence numbers they will get properly ordered.
      // - If (somehow) its 2 client sequence numbers they will get properly ordered.
      // - And as explained above if its 1-server, 1-client we don't really know
      // who truly logged first, so no much reason to add much complexity on compare.
      thisMeta.aSequenceNumber().compareTo(otherMeta.aSequenceNumber())
    }
  }

  data class SequenceMetadata(
    /** Log timestamp. */
    val timestamp: Instant,
    /**
     * [LogSequenceNumbering](thorg://notes/xd17pdufj2kbf01g20y3t0f)
     * */
    val sequenceNumBackend: Long,
  ) {
    /**
     * Returns the sequence number.
     *  */
    fun aSequenceNumber(): Long = sequenceNumBackend
  }
}

private fun OutDataLine.toLogLine(): LogLine = LogLine.Companion.fromOutDataLine(this)
