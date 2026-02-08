package com.asgard.core.data

import com.asgard.core.data.value.SerializableVal
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.serialization.kotlinxJsonSerializer
import com.asgard.core.util.formatStackTraceFramesDeduped
import com.asgard.core.util.formatStackTraceFramesOnly
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SerializableThrowable(
  @SerialName("class") val className: String,
  val stackTrace: String,
  val message: String,
  val values: List<SerializableVal>,
  val cause: SerializableThrowable? = null,
) : AsgardSerializable {
  override fun toJson(): String = kotlinxJsonSerializer.encodeToString(serializer(), this)

  companion object {
    private const val MAX_CAUSE_DEPTH = 20

    fun fromThrowable(throwable: Throwable): SerializableThrowable =
      fromThrowableInternal(
        throwable = throwable,
        parentThrowable = null,
        depth = 0,
        seenExceptions = emptySet(),
      )

    private fun fromThrowableInternal(
      throwable: Throwable,
      parentThrowable: Throwable?,
      depth: Int,
      seenExceptions: Set<Throwable>,
    ): SerializableThrowable {
      // Detect cycle using identity comparison or depth limit
      val causeTruncated = depth >= MAX_CAUSE_DEPTH || seenExceptions.any { it === throwable }

      val newSeenExceptions =
        if (causeTruncated) {
          seenExceptions
        } else {
          seenExceptions + throwable
        }

      return if (throwable is AsgardBaseException) {
        asgardBaseException(throwable, parentThrowable, depth, newSeenExceptions, causeTruncated)
      } else {
        fallback(throwable, parentThrowable, depth, newSeenExceptions, causeTruncated)
      }
    }

    private fun asgardBaseException(
      throwable: AsgardBaseException,
      parentThrowable: Throwable?,
      depth: Int,
      seenExceptions: Set<Throwable>,
      causeTruncated: Boolean,
    ): SerializableThrowable =
      SerializableThrowable(
        stackTrace = getStackTrace(throwable, parentThrowable),
        className = throwable::class.qualifiedName!!,
        message = throwable.message ?: "",
        values = throwable.values.map { it.toSerializableVal() },
        cause =
          if (causeTruncated) {
            null // Don't recurse - cycle or depth limit reached
          } else {
            throwable.cause?.let { fromThrowableInternal(it, throwable, depth + 1, seenExceptions) }
          },
      )

    private fun fallback(
      throwable: Throwable,
      parentThrowable: Throwable?,
      depth: Int,
      seenExceptions: Set<Throwable>,
      causeTruncated: Boolean,
    ): SerializableThrowable =
      SerializableThrowable(
        className = throwable::class.qualifiedName ?: throwable::class.simpleName ?: "Unknown",
        stackTrace = getStackTrace(throwable, parentThrowable),
        message = throwable.message ?: "",
        values = listOf(),
        cause =
          if (causeTruncated) {
            null // Don't recurse - cycle or depth limit reached
          } else {
            throwable.cause?.let { fromThrowableInternal(it, throwable, depth + 1, seenExceptions) }
          },
      )

    private fun getStackTrace(
      throwable: Throwable,
      parentThrowable: Throwable?,
    ): String =
      if (throwable is AsgardBaseException && throwable.shouldOmitStackTraceFromLogging) {
        "[omitted]"
      } else {
        formatStackTraceFramesDeduped(throwable, parentThrowable)
      }
  }
}

fun Throwable.toSerializableThrowable(): SerializableThrowable = SerializableThrowable.fromThrowable(this)
