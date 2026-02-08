package com.thorg.core.index.nameIndex.impl

import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.index.nameIndex.AddedStub
import com.thorg.core.noteName.NoteNameUtil

/** Class to group up methods that are specific to addition of
 * new notes. */
internal class AdditionLogic(
  private val rawLogic: RawLogic,
) {
  fun addNewNotes(newNotes: List<Note>): List<AddedStub> {
    rawLogic.addToDirectIdx(newNotes)

    val addedStubs = mutableListOf<Note>()

    // Now we will go through each note and find the parent note:
    //   To create association from parent to each child.
    //
    // If the parent note does not exist then create a stub note, and continue processing.
    newNotes
      .filter { note -> note.hasParent }
      .forEach { noteWithParent ->
        val parentNoteNameLowercase = noteWithParent.parentNoteNameLowercase!!

        // Per characteristic of stubs, the leaf is guaranteed to have a vault.
        // [Stub Note](thorg://notes/dnlltvp0top7xbckks6bikx)
        // Hence, if we have started with a child note, that should have a vault.
        val stubsFromThisAdd =
          addAsStubIfAbsent(
            parentNoteNameLowercase,
            noteWithParent.vault,
          )
        addedStubs.addAll(stubsFromThisAdd)

        // Now lets register this child with the parent note name.
        rawLogic.registerChild(parentNoteNameLowercase, noteWithParent)
      }

    return addedStubs.map { AddedStub(it) }
  }

  /**
   * Creates the stub for note in question and its ancestors if they don't exist in the
   * direct index.
   *
   * The need will arise when we have examples of notes such as:
   * - a1
   * - a1.s2.a3
   *
   * Where there is hierarchy note a1.a2 that does not exist.
   *
   * @param lowercaseNameInQuestion The name of the note that we will add as a stub if the
   *                                name does not exist in direct index
   *                                It is expected that this note is an ancestor of some
   *                                real note.
   * @param vault The vault that the stub note will be deemed to belong to.
   *
   * Preconditions:
   * - All real notes that we are aware of have been added to
   *    [[NoteNameIndexImpl.directIdxFromLowercase]].
   *   Why important? We will assume that any notes that are not in the direct index but
   *   are within the naming hierarchy of notes, are to be added as stubs.
   *   Taking out above example [a1, a1.s2.a3] when we process [ a1.s2 ] with this
   *   method we need [ a1 ] to already exist in the direct index,
   *   otherwise we would end up deeming [ a1 ] as needed to be a stub.
   * */
  private fun addAsStubIfAbsent(
    lowercaseNameInQuestion: String,
    vault: Vault,
  ): List<Note> {
    val addedStubs = mutableListOf<Note>()

    if (rawLogic.getFromDirectIndex(lowercaseNameInQuestion).isNullOrEmpty()) {
      // We found a parent that does not exist, we need to create a stub
      // as there is a hole in the name index.
      val stub = rawLogic.createStub(lowercaseNameInQuestion, vault)
      addedStubs.add(stub)

      rawLogic.addToDirectIdx(stub)
      rawLogic.registerAsChildIfParentExists(stub)

      // If parent is also missing, then will recursively create stubs up the tree
      // until we hit a real note.
      val parentNoteName = NoteNameUtil.generateParentNoteName(lowercaseNameInQuestion)
      parentNoteName?.let {
        val parentStubs = addAsStubIfAbsent(it, vault)
        addedStubs.addAll(parentStubs)
      }
    }

    return addedStubs
  }
}
