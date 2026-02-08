package com.thorg.serverInterface.data.reply // Or your preferred package for API data types

import com.asgard.core.file.toJavaFile
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import com.thorg.core.data.context.data.Context
import com.thorg.core.data.context.data.ContextFile
import com.thorg.core.data.context.data.ContextItem
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.net.URI

/**
 * Serdeable representation of a ContextItem.
 * Intended for use in APIs.
 */
@Serializable
@Serdeable
@JsonTypeInfo(
  use = JsonTypeInfo.Id.NAME,
  include = JsonTypeInfo.As.PROPERTY,
  property = "__type",
)
@JsonSubTypes(
  JsonSubTypes.Type(value = ContextFile::class, name = "file"),
)
sealed interface ContextItemApiReply

/**
 * Serdeable representation of a ContextFile.
 * Contains the URI of the file.
 *
 * @param uri URI of the context file.
 */
@Serializable
@SerialName("file")
@Serdeable
data class ContextFileApiApiReply(
  @Contextual val uri: URI,
) : ContextItemApiReply,
  AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}

/**
 * Serdeable representation of a Context.
 * Intended for use in APIs.
 *
 * @param type The type of context.
 * @param items List of simplified context items.
 */
@Serializable
@Serdeable
data class ContextApiReply(
  val type: Context.Type,
  val items: List<ContextItemApiReply>,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object Companion {
    /**
     * Creates a [ContextApiReply] instance from a core [Context] object.
     * It converts complex [ContextItem]s into simpler, serializable representations ([ContextItem]).
     *
     * @param context The core Context object to convert.
     * @return A new [ContextApiReply] instance suitable for serialization.
     */
    fun from(context: Context): ContextApiReply? {
      if (context.isEmpty()) {
        return null
      }

      val itemsV1 =
        context.items.mapNotNull { item ->
          when (item) {
            is ContextFile -> {
              // Convert File/Path to URI
              ContextFileApiApiReply(
                uri =
                  item.file
                    .toJavaFile()
                    .toPath()
                    .toUri(),
              )
            }
            // Add cases for other ContextItem types here when implemented in the core
            // e.g., is ContextWebsite -> ContextWebsiteV1(uri = item.uri)
            // else -> null // Or throw an exception if unknown types are not allowed
          }
        }
      return ContextApiReply(
        type = context.type,
        items = itemsV1,
      )
    }

    /**
     * Represents an empty ContextV1, mirroring Context.EMPTY.
     */
    val EMPTY: ContextApiReply =
      ContextApiReply(
        type = Context.Type.SELF_ONLY,
        items = emptyList(),
      )
  }
}
