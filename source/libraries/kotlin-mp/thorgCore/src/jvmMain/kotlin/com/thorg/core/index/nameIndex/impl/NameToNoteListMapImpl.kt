package com.thorg.core.index.nameIndex.impl

import com.asgard.core.annotation.NotThreadSafe
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.extensions.isLowerCase
import com.asgard.core.util.verifyInNonRelease
import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NameToNoteListMap
import com.thorg.core.serialization.JsonUtil
import kotlinx.serialization.Serializable

@NotThreadSafe(NameToNoteListMap.WHY_NOT_THREAD_SAFE)
@Serializable
class NameToNoteListMapImpl : NameToNoteListMap {
  private val index: MutableMap<String, MutableList<Note>> = mutableMapOf()

  constructor(vararg entries: LowercaseNameToNoteList) {
    index.putAll(entries.map { it.toPair() })
  }

  override fun put(
    noteNameLowercase: String,
    notes: MutableList<Note>,
  ) {
    verifyNoteNameIsLowercase(noteNameLowercase)

    index[noteNameLowercase] = notes
  }

  override fun get(noteNameLowercase: String?): MutableList<Note>? = index[noteNameLowercase]

  override fun getOrPut(
    noteNameLowercase: String,
    default: MutableList<Note>,
  ): MutableList<Note> {
    verifyNoteNameIsLowercase(noteNameLowercase)

    return index.getOrPut(noteNameLowercase) { default }
  }

  override fun getNoteNameKeys(): Set<String> = index.keys

  override fun size(): Int = index.size

  override fun remove(noteNameLowercase: String) {
    index.remove(noteNameLowercase)
  }

  override fun valuesFlattened(): List<Note> = index.values.flatten()

  fun copyOfInternalMap(): Map<String, List<Note>> {
    // Note: this won't be a true deep copy as the [Note] objects are going to be
    // passed by reference.
    return index.mapValues { it.value.toList() }
  }

  override fun toJson(): String = JsonUtil.toJson(serializer(), this)

  override fun toString(): String {
    val stringBuilder = StringBuilder()

    stringBuilder.append("[")
    stringBuilder.append(
      index.entries.joinToString(", ") { (key, notes) ->
        val noteNames = notes.joinToString(", ") { it.noteNameOriginalCase }
        "[$key]->[$noteNames]"
      },
    )
    stringBuilder.append("]")
    return stringBuilder.toString()
  }

  private fun verifyNoteNameIsLowercase(noteNameLowercase: String) {
    verifyInNonRelease(
      { noteNameLowercase.isLowerCase() },
      {
        MessageWithValues(
          "Indexed note by name must be lowercase.",
          Val(noteNameLowercase, ValType.NOTE_NAME),
        )
      },
    )
  }
}

data class LowercaseNameToNoteList(
  val lowercaseNoteName: String,
  val notes: MutableList<Note>,
) {
  companion object

  fun toPair(): Pair<String, MutableList<Note>> =
    Pair(
      lowercaseNoteName,
      notes,
    )
}
