package com.thorg.core.index.nameIndex.extensions

import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NameToNoteListMap

/** Assert that the given note name is mapped to note. */
fun NameToNoteListMap.assertMapContains(
  name: String,
  note: Note,
) {
  val list = this.get(name.lowercase())
  if (list == null) {
    throw AssertionError("No note list found for name: [$name]")
  }

  if (!list.contains(note)) {
    throw AssertionError("Note list for name [$name] does not contain note: [$note]")
  }
}

fun NameToNoteListMap.assertMapDoesNotContain(name: String) {
  val list = this.get(name.lowercase())
  if (list != null) {
    throw AssertionError("Note list found for name: [$name]")
  }
}
