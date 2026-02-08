package com.thorg.core.testExtensions

import com.thorg.core.data.core.Note
import io.kotest.matchers.collections.shouldNotContain

fun List<Note>.shouldNotContainNoteWithOriginalName(noteName: String) {
  this.map { it.noteNameOriginalCase }.shouldNotContain(noteName)
}

fun List<Note>.getOneAndOnlyByOriginalName(noteNameOriginalCase: String): Note {
  val matchingNotes = this.filter { it.noteNameOriginalCase == noteNameOriginalCase }

  if (matchingNotes.size != 1) {
    throw AssertionError(
      "Expected to find one and only one note with noteNameOriginalCase=[$noteNameOriginalCase]. " +
        "Found [${matchingNotes.size}] notes with this name. " +
        "The notes are: $matchingNotes",
    )
  }

  return matchingNotes[0]
}

fun List<Note>.shouldHaveOnlyTheFollowingNoteNames(expectedNoteNamesOriginalCase: List<String>) {
  this.shouldHaveOnlyTheFollowingNoteNames(*expectedNoteNamesOriginalCase.toTypedArray())
}

fun List<Note>.shouldHaveNoteNames(
  expectedNoteNames: List<String>,
  additionalMsg: String = "",
) {
  val originalNoteNamesPresent = this.map { it.noteNameOriginalCase }

  shouldContainAll(originalNoteNamesPresent, expectedNoteNames, additionalMsg)
}

fun List<Note>.shouldHaveOnlyTheFollowingNoteNames(vararg expectedNoteNamesOriginalCase: String) {
  val originalNoteNamesPresent = this.map { it.noteNameOriginalCase }
  val expectedNoteNamesList = expectedNoteNamesOriginalCase.toList()

  shouldContainAll(originalNoteNamesPresent, expectedNoteNamesList)
  shouldNotHaveExtra(originalNoteNamesPresent, expectedNoteNamesList)
}

private fun List<Note>.shouldNotHaveExtra(
  originalNoteNamesPresent: List<String>,
  expectedNoteNamesOriginalCaseList: List<String>,
) {
  if (this.size != expectedNoteNamesOriginalCaseList.size) {
    val thisNoteNamesSet = originalNoteNamesPresent.toMutableSet()
    expectedNoteNamesOriginalCaseList.forEach {
      thisNoteNamesSet.remove(it)
    }

    throw AssertionError(
      "There are extra ${this.size - expectedNoteNamesOriginalCaseList.size} extra notes." +
        " The extra notes are: $thisNoteNamesSet",
    )
  }
}

private fun shouldContainAll(
  originalNoteNamesPresent: List<String>,
  expectedNoteNamesList: List<String>,
  additionalMsg: String = "",
) {
  if (originalNoteNamesPresent.containsAll(expectedNoteNamesList).not()) {
    var msg =
      "Expected to find all of the following note names: $expectedNoteNamesList. " +
        "Found the following note names: $originalNoteNamesPresent, " +
        "Missing: ${expectedNoteNamesList.filter { originalNoteNamesPresent.contains(it).not() }}."

    if (additionalMsg.isNotBlank()) {
      msg += " $additionalMsg"
    }

    throw AssertionError(
      msg,
    )
  }
}
