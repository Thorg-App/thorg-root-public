package com.thorg.testsetup.extensions

import com.thorg.core.data.core.Note
import com.thorg.core.data.response.FoundNoteBundle
import com.thorg.core.testExtensions.shouldHaveOnlyTheFollowingNoteNames
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.shouldBe
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Case-insensitive
 *
 * TODO: move to com.thorg.testExtensions namespace.
 * */
fun FoundNoteBundle.assertContainsNoteWithName(name: String) {
  if (!this.hasNoteWithName(name)) {
    println("NoteBundle does not contain note with name $name")
    println("Note names in bundle:")
    this.asNotes().forEach {
      println("Note name: ${it.noteNameOriginalCase}")
    }

    throw AssertionError("NoteBundle does not contain note with name $name")
  }

  assertTrue(message = "NoteBundle does not contain note with name $name") {
    this.hasNoteWithName(name)
  }
}

/** Case-insensitive */
fun FoundNoteBundle.assertDoesNotContainNoteWithName(name: String) {
  assertFalse(message = "NoteBundle contains note with name $name (expected not to contain)") {
    this.hasNoteWithName(name)
  }
}

fun FoundNoteBundle.getNoteAtIndex(index: Int): Note = this.searchResults.get(index).note

infix fun FoundNoteBundle.shouldHaveTopNoteName(expectedTopResultNoteName: String) {
  if (this.topResultNoteOrNull()?.noteNameOriginalCase != expectedTopResultNoteName) {
    throw AssertionError(
      "Expected top note name to be $expectedTopResultNoteName, but was ${
        this.topResultNoteOrNull()?.noteNameOriginalCase
      }, bundle notes are: ${
        this.asNotes().map { it.noteNameOriginalCase }
      }",
    )
  }
}

fun FoundNoteBundle.topResultNoteOrNull(): Note? = searchResults.firstOrNull()?.note

fun FoundNoteBundle.shouldBeEmpty(additionalMessage: String = "") {
  val actualSize = this.asNotes().size

  if (actualSize > 0) {
    throw AssertionError("Expected the size of notes to be zero, but was [$actualSize]. $additionalMessage")
  }
}

fun FoundNoteBundle.shouldNotBeEmpty(additionalMessage: String = "") {
  val actualSize = this.asNotes().size

  if (actualSize == 0) {
    throw AssertionError("Expected the size of notes to be non-zero, but was [$actualSize]. $additionalMessage")
  }
}

infix fun FoundNoteBundle.shouldHaveSize(expectedNoteSize: Int) {
  val actualSize = this.asNotes().size

  if (actualSize != expectedNoteSize) {
    throw AssertionError(
      "Expected the size of notes to be $expectedNoteSize, but was $actualSize. Current notes in bundle are: ${
        this.asNotes().map { it.noteNameOriginalCase }
      }",
    )
  }
}

fun FoundNoteBundle.shouldHaveOnlyTheFollowingNoteNames(vararg expectedNoteNames: String) {
  this.asNotes().shouldHaveOnlyTheFollowingNoteNames(*expectedNoteNames)
}

infix fun FoundNoteBundle.shouldHaveNoteNames(names: List<String>) {
  this.asNotes().map { it.noteNameOriginalCase } shouldContainAll names
}

infix fun FoundNoteBundle.shouldNotHaveNoteNames(names: List<String>) {
  val noteNamesInBundle = this.asNotes().map { it.noteNameOriginalCase.lowercase() }
  val lowerCaseNames = names.map { it.lowercase() }

  val intersection = noteNamesInBundle.intersect(lowerCaseNames)

  if (intersection.isNotEmpty()) {
    throw AssertionError("Expected note bundle to not have note names $names, but found these in bundle: $intersection")
  }
}

infix fun FoundNoteBundle.shouldHaveNoteNamesInOrder(names: List<String>) {
  this.asNotes().map { it.noteNameOriginalCase } shouldBe names
}
