package com.asgard.core.context

import com.asgard.core.annotation.AnchorPoint
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.coroutines.CoroutineContext

/**
 * [RequestId](thorg://notes/lb9p59qotb9ere7ycv365tu)
 *
 * Coroutine context element that holds the request ID.
 *
 * Get this via [getCurrentRequestId].
 *
 * Propagates through all coroutine dispatcher switches, enabling
 * request tracing in async/concurrent operations.
 *
 * Example:
 * ```
 * withContext(RequestId("req-123")) {
 *   getCurrentRequestId() // Returns "req-123"
 *
 *   withContext(Dispatchers.IO) {
 *     getCurrentRequestId() // Still "req-123"
 *   }
 * }
 * ```
 *
 * This should be set from the entry point of a request (e.g., HTTP handler).
 * Ideally in the future we will get the request ID from the client/request headers,
 * so that we can better trace requests across service boundaries.
 *
 * ### Related
 * - [Sandbox Example](http://www.glassthought.com/notes/edmg4utgofi0mzhqmxv6qv3)
 */
@AnchorPoint("anchor_point.iEBAKp4v6gFx9AzHoAQv36k0.E")
@Serializable(with = RequestIdAsSimpleStringSerializer::class)
data class RequestId(
  val id: String,
) : CoroutineContext.Element {
  companion object Key : CoroutineContext.Key<RequestId>

  override val key: CoroutineContext.Key<*> = Key
}

suspend fun getCurrentRequestId(): RequestId? = currentCoroutineContext()[RequestId]

/**
 * Serializes RequestId as a simple string (its id value) instead of
 * an object with an "id" field.
 */
private object RequestIdAsSimpleStringSerializer : KSerializer<RequestId> {
  override val descriptor: SerialDescriptor =
    PrimitiveSerialDescriptor("RequestId", PrimitiveKind.STRING)

  override fun serialize(
    encoder: Encoder,
    value: RequestId,
  ) {
    encoder.encodeString(value.id)
  }

  override fun deserialize(decoder: Decoder): RequestId = RequestId(decoder.decodeString())
}
