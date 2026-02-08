@file:OptIn(kotlin.time.ExperimentalTime::class, kotlinx.serialization.ExperimentalSerializationApi::class)

package com.asgard.core.out.data

import com.asgard.core.context.RequestId
import com.asgard.core.data.value.SerializableVal
import com.asgard.core.out.ThreadInfo
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import kotlinx.serialization.Contextual
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** This class is used to serialize a log line as JSON in JSONL output file. */
@Serializable
data class LogLine(
  /** [logLevel (server)](thorg://notes/wpbam3xxs8ekfezihg894b8) */
  val level: String,
  /**
   * #### Why is this here if we have [level]:
   * For compatability with client side logging.
   *
   * On client side we have to dumb down our log levels to fit with standard
   * values, but we still want to retain ability to filter by our own
   * levels hence we add 'log_level' field alongside 'level' field.
   *
   * log_level is what you really want to use.
   * */
  @SerialName("log_level")
  val logLevel: String,
  val clazz: String?,
  val message: String,
  val values: List<SerializableVal>,
  /**
   * [sequenceNum (server)](thorg://notes/aqhyezjo9w482gx0drwkn0u)
   * must be used in combination with [origin].
   * .*/
  val sequenceNum: Long?,
  /** [timestamp](thorg://notes/j9yle5vs70i31jccyquo4a2) */
  @Contextual val timestamp: Instant,
  /** [origin (server)](thorg://notes/aqoxb4nkicpglo3mt51eg9t) */
  @EncodeDefault
  val origin: String = "server",
  // Shortened to make it easy to type the field out when dealing with json.
  val reqId: RequestId? = null,
  @SerialName("thread")
  val threadInfo: ThreadInfo? = null,
  /** Process ID for identifying log origin in the case where multiple server
   *  instances are running on the same workspace (which is not expected). */
  val pid: Long,
) : AsgardSerializable {
  companion object {
    fun fromJson(json: String): LogLine = AsgardJson.fromJson(serializer(), json)

    fun fromOutDataLine(outDataLine: OutDataLine) =
      LogLine(
        // [WinstonDailyRotatingFileSink simplified-log-levels](thorg://notes/5lhs4xl5dv122k3qsud89oq)
        // while log_level is going to hold the original log level value.
        level =
          outDataLine.logLevel.simplifiedLogLevel.name
            .lowercase(),
        logLevel = outDataLine.logLevel.name.lowercase(),
        clazz = outDataLine.clazz,
        message = outDataLine.message,
        // We lowercase to closer align with client logging library ('winston') which
        // has lower case logging levels.
        values = outDataLine.values.map { it.toSerializableVal() },
        sequenceNum = outDataLine.sequenceMetadata.sequenceNumBackend,
        timestamp = outDataLine.sequenceMetadata.timestamp,
        reqId = outDataLine.requestId,
        threadInfo = outDataLine.threadInfo,
        pid = outDataLine.pid,
      )
  }

  private var asJsonStringCache: String? = null

  override fun toJson(): String {
    if (asJsonStringCache == null) {
      asJsonStringCache = AsgardJson.toJson(serializer(), this)
    }
    return asJsonStringCache!!
  }
}
