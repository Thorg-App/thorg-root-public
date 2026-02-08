package com.thorg.core.data.impl

import com.asgard.core.util.hash.toSha256
import com.thorg.core.data.NoteCompositeByNameFiltered
import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.noteName.NoteNameUtil

/**
 * The class itself is mutable and used during construction. However, once it's
 * made it will only be accessed through interface [[NoteCompositeByNameFiltered]]
 * which does not allow mutation.
 * */
data class NoteCompositeByNameFilteredMutable(
  override val noteNameLowercase: String,
  override val notes: List<Note>,
  override val children: MutableList<NoteCompositeByNameFilteredMutable> = mutableListOf(),
  val noteNameIndex: NoteNameIndex,
) : NoteCompositeByNameFiltered {
  private var parentField: NoteCompositeByNameFilteredMutable? = null
  private var _id: String? = null

  fun addChild(composite: NoteCompositeByNameFilteredMutable) {
    children.add(composite)
  }

  fun setParent(parentComposite: NoteCompositeByNameFilteredMutable) {
    parentField = parentComposite
  }

  override val id: String
    get() {
      if (_id == null) {
        _id = noteNameLowercase.toSha256()
      }
      return _id!!
    }

  override suspend fun updatedMillis(): Long {
      return notes.maxOfOrNull { n -> n.updatedMillis() } ?: 0
    }

  override suspend fun title(): String {
    if (notes.isEmpty()) {
      val titleFromMatchingNote: String? =
        noteNameIndex
          .notesForName(noteNameLowercase)
          .maxByOrNull { n -> n.title.length }
          .let {
            it?.title
          }

      return titleFromMatchingNote ?: NoteNameUtil.extractLastPartOfNoteName(noteNameLowercase)
    }

    return notes.maxByOrNull { n -> n.title.length }.let {
      it?.title ?: ""
    }
  }

  override val parent: NoteCompositeByNameFiltered?
    get() = parentField
}
