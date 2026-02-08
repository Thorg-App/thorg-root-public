package com.thorg.core.data.extensions

import com.thorg.core.data.response.FoundNoteBundle

fun FoundNoteBundle.areAllStubs(): Boolean = asNotes().all { it.isStub }

fun FoundNoteBundle.containsNoteWithNameNoCase(name: String): Boolean =
  this.searchResults.any {
    it.note.noteNameLowercase == name.lowercase()
  }
