package com.thorg.core.data.response

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import kotlinx.serialization.Serializable

@AnchorPoint("anchor_point.nrnr8vdyPi6pgAGwI6bAhpcz")
@Serializable
class FoundNoteBundle(
  val searchResults: List<SearchResult>,
) {
  val size: Int get() = searchResults.size

  fun isEmpty(): Boolean = searchResults.isEmpty()

  fun isNotEmpty(): Boolean = searchResults.isNotEmpty()

  /**
   * Checks whether the bundle has a note with given name (case-insensitive).
   *
   * [[Note.noteNameLowercase]] is used to perform the check.
   * */
  fun hasNoteWithName(name: String): Boolean = searchResults.any { it.note.noteNameLowercase == name.lowercase() }

  fun asNotes(): List<Note> = searchResults.map { it.note }

  /**
   * Adds the bundle of notes to the end of current note bundle.
   *
   * If there are any duplicates (based on note ID), the duplicates are not added,
   * so that anything that exists in previous bundle takes order precedence over
   * the added bundle contents.
   */
  fun addDeduplicating(bundleToAddAtEnd: FoundNoteBundle): FoundNoteBundle {
    val newList = searchResults.toMutableList()
    // Use note IDs for deduplication instead of Note object references
    val existingNoteIds = this.searchResults.map { it.note.id }.toMutableSet()

    bundleToAddAtEnd.searchResults.forEach {
      if (!existingNoteIds.contains(it.note.id)) {
        existingNoteIds.add(it.note.id)
        newList.add(it)
      }
    }

    return FoundNoteBundle(newList)
  }

  fun truncate(max: Int?): FoundNoteBundle {
    if (max == null) {
      return this
    }
    return FoundNoteBundle(searchResults.take(max))
  }
}
