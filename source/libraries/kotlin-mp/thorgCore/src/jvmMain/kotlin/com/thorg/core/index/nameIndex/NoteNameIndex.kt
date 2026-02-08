package com.thorg.core.index.nameIndex

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.FilePath
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.AsgardDebugStateDumpable
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProvidersWithoutNameIndex
import com.thorg.core.index.nameIndex.impl.NoteNameIndexImpl

/**
 * [NoteNameIndex](thorg://notes/5oycwc2vuh3kbozkbjeogeg)
 *
 * We offload responsibility of associating parent->children notes to this
 * index instead of having to keep collections of parent/children relationships
 * within individual note instances.
 *
 * One big motivation for this approach is when we have cases like
 * vault1: a1, a1.a2
 * vault2: a1, a1.a2
 *
 * We avoid having to keep duplicate children collection of [vault1: a1.a2, vault2: a1.a2]
 * for each separate a1 note, hence when we need to make updates we need to update
 * a single index in regard to hierarchy rather than update multiple instances of notes.
 *
 ** */
@AnchorPoint("anchor_point.z32HWWirlQcxpnmewEUxeeFg")
interface NoteNameIndex : AsgardDebugStateDumpable {
  suspend fun notesForName(noteNameLowercase: String): List<Note>

  /**
   *  Get the child notes of given note. Will be empty list when note is childless.
   *
   * [[ThorgDocNoteId.NoteChildren]]
   *  */
  suspend fun childrenOf(note: Note): List<Note>

  /**
   * Gets the children for the note name, the name needs to be of complete segment.
   *
   * For example, let say we have a note name:
   * [ someInterestingParent.withSomeChild ]
   *
   * To call this method for above note name,
   * - must pass the full segment of `someInterestingParent`,
   * - cannot pass just `someInteresting`
   * - cannot pass `someInterestingParent.with`
   *
   * `someInterestingParent` does not have to exist as a real note (can be a stub).
   * */
  suspend fun childrenOf(fullSegmentNoteNameCaseInsensitive: String): List<Note>

  /**
   * Get the parent notes of the given note. Will be empty list when asking
   * parents for top level note.
   *
   * [[ThorgDocNoteId.NoteParents]]
   * */
  suspend fun parentsOf(note: Note): List<Note>


  /**
   * Returns the ancestor chain from rootmost ancestor to self (inclusive).
   * For a note like `grandparent.parent.child`, returns [grandparent, parent, child].
   *
   * In multi-vault scenarios where a note has multiple parents, picks
   * the parent from the same vault as the note (if exists), otherwise arbitrary.
   */
  suspend fun ancestorsAndMe(note: Note): List<Note>

  /**
   * Returns all descendants of the given note recursively.
   * Warning: Can be expensive for notes with many descendants.
   * Excludes self.
   */
  suspend fun descendantsOf(note: Note): List<Note>

  suspend fun size(): NoteNameIndexSize

  suspend fun updateIndexWithNotes(
    addedOrModifiedNotes: List<Note>,
    deletedNotePaths: List<FilePath> = listOf(),
  ): NameIndexUpdateResult

  companion object {
    fun standard(
      outFactory: OutFactory,
      noteSupportProviders: NoteSupportProvidersWithoutNameIndex,
    ): NoteNameIndex = NoteNameIndexImpl.standard(outFactory, noteSupportProviders)
  }
}

data class NoteNameIndexSize(
  val directIdxSize: Int,
  val childIdxSize: Int,
)
