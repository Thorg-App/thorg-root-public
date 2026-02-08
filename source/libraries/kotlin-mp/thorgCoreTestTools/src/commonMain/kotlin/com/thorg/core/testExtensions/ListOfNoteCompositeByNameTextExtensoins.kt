package com.thorg.core.testExtensions

import com.thorg.core.data.NoteCompositeByNameFiltered
import io.kotest.matchers.collections.shouldContainAll

fun List<NoteCompositeByNameFiltered>.getOneAndOnlyOneByName(name: String): NoteCompositeByNameFiltered {
  val filtered = this.filter { it.noteNameLowercase == name.lowercase() }

  if (filtered.size != 1) {
    throw AssertionError(
      "Expected to find one and only one note with name $name. " +
        "Found ${filtered.size} notes with this name. " +
        "The notes are: $filtered",
    )
  }

  return filtered[0]
}

fun List<NoteCompositeByNameFiltered>.shouldHaveOnlyTheFollowingNoteNames(vararg expectedNoteNames: String) {
  this.map { it.noteNameLowercase }.shouldContainAll(expectedNoteNames.map { it.lowercase() })

  if (this.size != expectedNoteNames.size) {
    val thisNoteNamesSet = this.map { it.noteNameLowercase }.toMutableSet()
    expectedNoteNames.forEach {
      thisNoteNamesSet.remove(it)
    }

    throw AssertionError(
      "There are extra ${this.size - expectedNoteNames.size} extra notes." +
        " The extra notes are: $thisNoteNamesSet",
    )
  }
}
