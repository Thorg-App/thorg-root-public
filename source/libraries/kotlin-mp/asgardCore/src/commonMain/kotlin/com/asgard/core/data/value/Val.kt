package com.asgard.core.data.value

import com.asgard.AsgardEnvironment
import com.asgard.core.data.SerializableThrowable
import com.asgard.core.file.File
import com.asgard.core.serialization.AsgardCompactSerializable
import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.serialization.kotlinxJsonSerializer
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.core.util.hash.hash
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/**
 * This does not deal with sensitivity but can be used to "highlight" certain values
 * for easier discoverability. For example when we are developing allowing us to add
 * color for particular value to stand out. */
enum class HighlightTrait {
  HIGHLIGHTED,
}

@Serializable
data class SerializableVal(
  val value: JsonElement,
  val type: ValType,
  val description: String? = null,
  val highlightedTrait: HighlightTrait? = null,
  val name: String? = null,
) : AsgardSerializable {
  override fun toJson(): String = kotlinxJsonSerializer.encodeToString(serializer(), this)
}

/**
 * Typed value that allows us to deal with sensitive appropriately down the road.
 *
 * Mostly will be used as log value.
 *
 * Note: [Val (Class)](thorg://notes/2ijqauh36b067h9kb1hw0ad)
 * */
open class Val(
  val value: Any?,
  val valType: ValType,
  // TODO: should we collapse 'name' and description of 'Val' into a single field?
  val description: String? = null,
  val highlightedTrait: HighlightTrait? = null,
  /**
   * While description can be a human-readable string name is meant to be used for
   * more structured use cases such as naming metric data with particular name.*/
  val name: String? = null,
) : AsgardSerializable {
  constructor(file: File, type: ValType = ValType.FILE) : this(file, type, description = null)
  constructor(thorgDocNoteId: ThorgDocNoteId) : this(thorgDocNoteId, ValType.SERVER_DOC_NOTE_ID)
  constructor(e: Throwable, description: String? = null) : this(
    e,
    ValType.THROWABLE_KT,
    description = description,
  )

  init {
    if (AsgardEnvironment.buildType.shouldRunValidationsThatCanCrashApp) {
      // If value is 'null' then we will skip the class alignment check as 'isInstance' will fail on null.
      if (value != null && !valType.expectedValClass.isInstance(value)) {
        throw IllegalArgumentException(
          "Value=[$value] is not of expected_class=[${valType.expectedValClass}] " +
            "(from ValType=[$valType]). actual_class=[${value::class}]",
        )
      }
    }
  }

  override fun hashCode(): Int =
    hash(
      this.value,
      this.valType,
      this.description,
      this.name,
      this.highlightedTrait,
    )

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is Val) return false

    return this.value == other.value &&
      this.valType == other.valType &&
      this.description == other.description &&
      this.name == other.name &&
      this.highlightedTrait == other.highlightedTrait
  }

  override fun toString(): String = toJson()

  /**
   * Transform the current object to JSON. */
  override fun toJson(): String = toSerializableVal().toJson()

  // Note: Later we will want ot see if we can make Val serializable directly.
  fun toSerializableVal(): SerializableVal =
    try {
      serializableValCouldThrow()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      failedToConvertResponse()
    }

  private fun serializableValCouldThrow(): SerializableVal {
    // Build a JsonElement depending on the type
    val jsonElement: JsonElement =
      when {
        value == null -> {
          JsonNull
        }

        valType == ValType.THROWABLE_KT -> {
          Json.parseToJsonElement(safelyThrowableToJson())
        }

        value is AsgardCompactSerializable && value.shouldUseCompactForLogging -> {
          // Use compact serialization for logging if available and enabled
          Json.parseToJsonElement(value.toCompactJson())
        }

        value is AsgardSerializable -> {
          // Parse the raw JSON string as a JsonElement.
          //
          // [Optimization Candidate](thorg://notes/p9ctz0lssyyt3rlrarzli0v): we can avoid parsing
          // the value to string if we enforce that all AsgardSerializable interfaces also implement
          // toJsonElement() method.
          Json.parseToJsonElement(value.toJson())
        }

        else -> {
          JsonPrimitive(value.toString())
        }
      }

    return SerializableVal(
      value = jsonElement,
      type = valType,
      description = description,
      highlightedTrait = highlightedTrait,
      name = name,
    )
  }

  private fun failedToConvertResponse(): SerializableVal {
    val kClass =
      if (value == null) {
        null
      } else {
        value::class
      }

    val safeToString = safeToString(value)
    return SerializableVal(
      // Note we cannot do 'value.toString()' safely as that is likely the culprit in the first place.
      value =
        JsonPrimitive(
          "Failed to serialize value of class=[$kClass]. " +
            "This is indicative of a bug (or incorrectly mocked unit test mock). OriginalValType=[$valType]. toStringOfValue=[$safeToString]",
        ),
      type = ValType.ERROR_ON_SERIALIZATION,
      description = description,
      name = name,
    )
  }

  fun getValuePartAsString(): String {
    if (value == null) {
      return "null"
    }

    if (valType == ValType.THROWABLE_KT) {
      return safelyThrowableToJson()
    }

    // Check if the object is "AsgardSerializable"
    if (value is AsgardSerializable) {
      return value.toJson()
    }

    // Finally fallback to 'toString' method.
    return value.toString()
  }

  private fun safelyThrowableToJson(): String {
    try {
      val serializableThrowable = SerializableThrowable.fromThrowable(value as Throwable)

      return serializableThrowable.toJson()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      return "Failed to serialize throwable: ${e.message}. This is indicative of a bug. Likely someone assigned a non-Throwable value to ValType.THROWABLE. Value: $value"
    }
  }

  companion object
}

private fun safeToString(value: Any?): Any {
  if (value == null) {
    return "null"
  }

  return try {
    value.toString()
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    "Failed to get toString() for value of class=[${value::class}], to_string_failure_exception_message=[${e.message}]."
  }
}

class ValDoc(
  thorgDocNoteId: ThorgDocNoteId,
) : Val(thorgDocNoteId)

fun Val.Companion.noteId(noteId: String): Val = Val(noteId, ValType.NOTE_ID)

interface ValConvertible {
  fun toVal(): Val
}
