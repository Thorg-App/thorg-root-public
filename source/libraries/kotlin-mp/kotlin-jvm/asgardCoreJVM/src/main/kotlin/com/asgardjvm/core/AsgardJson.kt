package com.asgardjvm.core

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.core.util.DefaultIndenter
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.KotlinModule
import kotlin.coroutines.cancellation.CancellationException

class AsgardJson {
  companion object {
    val OBJECT_MAPPER = ObjectMapper()

    init {
      // This helps deal with Kotlin not having private constructor
      // for example when we have a data class like:
      //    data class ClassWithString(val string: String)
      //
      // Without KotlinModule when deserializing, we will get an exception like:
      //   com.fasterxml.jackson.databind.exc.MismatchedInputException: Cannot construct
      //   instance of `com.asgardjvm.core.ClassWithString`
      //   (although at least one Creator exists): cannot deserialize from Object
      //   value (no delegate- or property-based Creator)
      OBJECT_MAPPER.registerModule(KotlinModule.Builder().build())

      // Set the inclusion rule to ignore null fields.
      //
      // So that instead of something like this:
      // {"value":"thorg-vault-private","description":null,"name":null}
      //
      // We get this:
      // {"value":"thorg-vault-private"}
      OBJECT_MAPPER.setSerializationInclusion(JsonInclude.Include.NON_NULL)

      // NOTE: do not set object mapper to ignore unknown fields at mapper level.
      // If you need to ignore unknown fields, use @JsonIgnoreProperties(ignoreUnknown = true)
      // at the class level.

      // This module is needed to work with newer time classes like Instant.
      OBJECT_MAPPER.registerModule(JavaTimeModule())

      // Setting this SerializationFeature.WRITE_DATES_AS_TIMESTAMPS allows us to write
      // Instant as ISO8601 format.
      OBJECT_MAPPER.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)

      // Enable strict deserialization: fail if JSON is missing properties that map
      // to constructor parameters
      OBJECT_MAPPER.configure(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES, true)

      // Enable strict null handling: fail if JSON has explicit null values
      // for primitive types (boolean, int, etc.)
      OBJECT_MAPPER.configure(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES, true)
    }

    fun toJson(obj: Any): String = OBJECT_MAPPER.writeValueAsString(obj)

    fun <T> fromJson(
      json: String,
      valueType: Class<T>,
    ): T = OBJECT_MAPPER.readValue(json, valueType)

    /**
     * To be used in logging to make sure we don't throw while attempting to serialize an object
     * for more message context.
     *
     * Will return a string that contains the error message if serialization fails.
     * */
    fun toJsonNoThrow(obj: Any): String =
      try {
        AsgardJson.toJson(obj)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        "\"Failed to serialize object of class=${obj::class} to JSON, serialization-exception-msg: ${e.message}\""
      }

    fun toPrettyJson(obj: ObjectNode): String {
      // Create a DefaultPrettyPrinter
      val pp = DefaultPrettyPrinter()

      // Configure indentation with 2 spaces for both objects and arrays
      val indenter = DefaultIndenter("  ", "\n")
      pp.indentObjectsWith(indenter)
      pp.indentArraysWith(indenter)

      // Get the formatted JSON string - this will have " : " with spaces on both sides
      val formattedJson = OBJECT_MAPPER.writer(pp).writeValueAsString(obj)

      // Replace " : " with ": " to match the exact format expected by the tests
      return formattedJson.replace(" : ", ": ")
    }

    fun readAsJsonObjectNode(text: String): ObjectNode = OBJECT_MAPPER.readTree(text) as ObjectNode
  }
}
