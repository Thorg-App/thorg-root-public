@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.thorg.core.serialization

import com.asgard.core.serialization.KotlinTimeInstantSerializer
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.impl.NoteImpl
import com.thorg.core.data.core.impl.StubNoteImpl
import com.thorg.core.data.core.vault.impl.VaultImpl
import com.thorg.core.index.searchIndex.SimpleSearchRequest
import com.thorg.core.index.searchIndex.impl.SimpleSearchRequestImpl
import com.thorg.core.markdown.shallowParse.data.ShallowParsedData
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

/** Json util that uses kotlin json serialization.
 *
 * [JsonUtil](thorg://notes/xmlcc08qx80uk917s7r2azk)*/
class JsonUtil {
  companion object {
    val json: Json = createJsonMapper()

    @OptIn(ExperimentalSerializationApi::class)
    private fun createJsonMapper(): Json {
      val module =
        SerializersModule {
          // Register custom serializers for types used with @Contextual
          contextual(KotlinTimeInstantSerializer)

          // While regular classes can be serialized and deserialized without any additional
          // configuration, interfaces and abstract classes require additional configuration.
          this.polymorphic(SimpleSearchRequest::class) {
            subclass(SimpleSearchRequestImpl::class)
          }
          this.polymorphic(Note::class) {
            subclass(NoteImpl::class)
            subclass(StubNoteImpl::class)
          }
          this.polymorphic(Vault::class) {
            subclass(VaultImpl::class)
          }
          this.polymorphic(ShallowParsedData::class) {
            subclass(ShallowParsedData::class)
          }
        }

      return Json {
        serializersModule = module
        allowStructuredMapKeys = true

        // Makes it so we don't serialize Null values.
        encodeDefaults = false
        explicitNulls = false
      }
    }

    fun <T> toJson(
      serializer: SerializationStrategy<T>,
      value: T,
    ): String = json.encodeToString(serializer, value)

    fun toJsonElement(jsonAsString: String): JsonElement = json.parseToJsonElement(jsonAsString)

    fun <T> toJsonElement(
      serializer: SerializationStrategy<T>,
      value: T,
    ): JsonElement = json.encodeToJsonElement(serializer, value)
  }
}
