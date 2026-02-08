package com.thorg.core.index.nameIndex.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.FilePath
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.data.impl.NoteUtil
import com.thorg.core.index.nameIndex.AddedStub
import com.thorg.core.index.nameIndex.DeletedStub
import com.thorg.core.index.nameIndex.StubChanges

/**
 * Class to group logic that is concerned with deletion/depopulation
 *
 * [NoteNameIndex Deletion/Depopulation](thorg://notes/z2pwjyl6cqz8grkgbx6pfnp)
 * Any logical changes to deletion MUST be reflected in the deletion flow chart, otherwise
 * it will become hard to grasp the branching that happens during deletion.
 * */
internal class DeletionLogic(
  private val rawLogic: RawLogic,
  private val unexpectedSignaller: NoteNameIndexUnexpectedSignaller,
  private val outFactory: OutFactory,
) {
  val out = outFactory.getOutForClass(DeletionLogic::class)

  suspend fun depopulateNoteNameIndex(deletedNotePaths: List<FilePath>): StubChanges {
    val deletedStubs = mutableListOf<DeletedStub>()
    val addedStubs = mutableListOf<Note>()

    deletedNotePaths.forEach { notePath ->
      val pathResult = depopulateNotePath(notePath)
      deletedStubs.addAll(pathResult.deletedStubs)
      addedStubs.addAll(pathResult.addedStubs.map { it.note })
    }

    return StubChanges(
      addedStubs = addedStubs.map { AddedStub(it) },
      deletedStubs = deletedStubs,
    )
  }

  private suspend fun depopulateNotePath(notePath: FilePath): StubChanges {
    val lowercaseNoteName = NoteUtil.extractLowercaseNoteName(notePath)

    val realNote = getMatchingRealNoteForDeletionOrNull(lowercaseNoteName, notePath)
    if (realNote == null) {
      // Logging should have happened in getMatchingRealNoteForDeletion
      return StubChanges(emptyList(), emptyList())
    }

    // [REAL_NOTE] => It's a real note from this point onwards
    val childList = rawLogic.getFromChildIndex(lowercaseNoteName)

    return if (childList.isNullOrEmpty()) {
      deletionNoChildren(realNote)
    } else {
      deletionHasChildren(realNote, childList, lowercaseNoteName)
    }
  }

  /** This function performs deletion for a note that does NOT have children.
   *  It assumes that the check for absense of children already has been done
   *  prior to calling it.
   *
   *  Look at the following for visualization of cases:
   *  [Deleting note that does NOT have children](thorg://notes/cuhfslcj2k80wb0goeo24y6)
   *  */
  private suspend fun deletionNoChildren(note: Note): StubChanges {
    // NOTE_NO_CHILDREN => fully remove the note from indexes
    val deletedStubs = mutableListOf<DeletedStub>()

    deletedStubs.addAll(
      deleteNoteFromIndexesWithoutReplacement(note),
    )

    // PROCESS_PARENT_OF_FULLY_DELETED_NOTE
    val parentName = note.parentNoteNameLowercase
    if (parentName.isNullOrEmpty()) {
      // There is no parent note.
      // WE_ARE_TOP_LEVEL_NOTE => nothing more to do
      return StubChanges(emptyList(), deletedStubs)
    }

    // PARENT_EXISTS => is the parent real or stub?
    val parentNotes = rawLogic.getFromDirectIndex(parentName)
    val parentNote = parentNotes?.firstOrNull()

    if (parentNote == null) {
      unexpectedSignaller.signalUnexpectedCaseDuringDeletion(
        DeletionUnexpectedCase.PARENT_OF_NON_TOP_LEVEL_NOTE_NOT_FOUND_IN_DIRECT_INDEX,
        note.filePath,
      )
      return StubChanges(emptyList(), deletedStubs)
    }

    if (!parentNote.isStub) {
      // Parent is real => we do nothing (leave parent alone)
      return StubChanges(emptyList(), deletedStubs)
    } else {
      // Parent is stub => Does stub parent have children?
      val parentChildren = rawLogic.getFromChildIndex(parentName)

      if (parentChildren.isNullOrEmpty()) {
        // PARENT_IS_A_STUB_WITHOUT_CHILDREN => remove it, recursively
        val parentDeletionResult = deletionNoChildren(parentNote)

        deletedStubs.addAll(parentDeletionResult.deletedStubs)

        return StubChanges(
          addedStubs = parentDeletionResult.addedStubs,
          deletedStubs = deletedStubs,
        )
      } else {
        // PARENT_IS_A_STUB_WITH_CHILDREN => do nothing as we deem that some child
        // of that parent is going to lead to leaf real note.
        return StubChanges(emptyList(), deletedStubs)
      }
    }
  }

  /** Deletion logic for a real note that has children.
   *
   *  Look at the following for visualization of cases:
   *  [Deleting note that does have children](thorg://notes/ubk0cenrej59tqk20k5yw56)*/
  private suspend fun deletionHasChildren(
    realNote: Note,
    childList: MutableList<Note>,
    lowercaseNoteName: String,
  ): StubChanges {
    val deletedStubs = deleteNoteFromIndexesWithoutReplacement(realNote)

    // 2) Check if there are any other real notes left for this name
    val notesStillLeft = rawLogic.getFromDirectIndex(lowercaseNoteName)
    val stillHasOtherRealNote = notesStillLeft?.any { !it.isStub } == true

    if (stillHasOtherRealNote) {
      // (Has name alternates) => No stub is created; we're done
      return StubChanges(emptyList(), deletedStubs)
    } else {
      // (No name alternate) => Create a stub in its place

      // First validate that there are in fact no stubs (checking for unexpected case)
      if (!notesStillLeft.isNullOrEmpty() && notesStillLeft.any { it.isStub }) {
        // We just deleted a note. So we would expect either there to be a real note alternate
        // (same named note in another vault). Or there to be no notes. While we have found
        // a stub. This is unexpected.
        unexpectedSignaller.signalUnexpectedCaseDuringDeletion(
          DeletionUnexpectedCase.FOUND_STUB_NEXT_TO_REAL_NOTE,
          realNote.filePath,
        )
        return StubChanges(emptyList(), deletedStubs)
      }

      val stubNote =
        rawLogic.createStub(
          lowercaseNoteName,
          // For now, we will just pick the vault of first child. Later we might want to get
          // smarter of how we choose vaults for stubs.
          childList.first().vault,
        )

      rawLogic.addToDirectIdx(stubNote)
      rawLogic.registerAsChildIfParentExists(stubNote)

      return StubChanges(
        addedStubs = listOf(AddedStub(stubNote)),
        deletedStubs = deletedStubs,
      )
    }
  }

  /** Get the note that matches the given path for deletion or NULL in the unexpected case.
   *
   *  See 'UNEXPECTED_DURING_DELETION' part of deletion flow chart. */
  private suspend fun getMatchingRealNoteForDeletionOrNull(
    noteName: String,
    notePath: FilePath,
  ): Note? {
    val noteList = rawLogic.getFromDirectIndex(noteName)
    if (noteList == null) {
      // [StagingArea: duplicates can happen](thorg://notes/yrofxxog8w774rfrfat7guv)
      // These are not expected to happen often. Hence, logging as info.
      out.info(
        "no note found during deletion, likely a duplicate deletion event [thorg://notes/yrofxxog8w774rfrfat7guv]",
        Val(notePath, ValType.FILE_PATH_TYPED),
      )
      return null
    }

    val matchingNote = noteList.find { note -> NoteUtil.doesNoteMatchFilePath(note, notePath) }

    if (matchingNote == null) {
      // [StagingArea: duplicates can happen](thorg://notes/yrofxxog8w774rfrfat7guv)
      //
      // We have found a list of notes for the note name but none match the absolute path.
      // This could happen in the case of duplicate deletion event slipping through the staging area.
      // While there is a note with the same name in a different vault (which would explain why
      // there is a list of notes for the name).
      out.info(
        "no note found during deletion, likely a duplicate deletion event and likely a note with same name does exist in different vault. [thorg://notes/yrofxxog8w774rfrfat7guv]",
        Val(notePath, ValType.FILE_PATH_TYPED),
      )

      return null
    }

    if (matchingNote.isStub) {
      // [Unexpected Deletion note_is_a_stub](thorg://notes/kjnvri4rsbxio7nmenr83s3)
      out.info(
        "Requested a deletion of a stub note; " +
          "We have noticed that this could happen if there is rapid changes hierarchy. " +
          "Since this is a stub note, it will be cleaned up from the index when it's descendents are no longer present.",
        Val(notePath, ValType.FILE_PATH_TYPED),
      )

      return null
    }

    return matchingNote
  }

  /**
   * DELETE_SINGLE_NOTE_WITHOUT_REPLACEMENT
   *
   * Removes a SINGLE note (stub or real) from both indices fully:
   * - Removes from directIdxFromLowercase
   * - Removes from childrenIdxFromLowercase (if it appears there)
   *
   * Does NOT Perform any recursion up the hierarchy.
   * Does NOT Perform any replacement (does not replace real notes with stubs).
   */
  private suspend fun deleteNoteFromIndexesWithoutReplacement(note: Note): List<DeletedStub> {
    val deletedStubs =
      if (note.isStub) {
        listOf(DeletedStub(note))
      } else {
        emptyList()
      }

    removeNoteFromDirectIndex(note)
    removeNoteFromChildrenIndex(note)

    return deletedStubs
  }

  /**
   * Helper to remove a note from `directIdxFromLowercase`.
   */
  private suspend fun removeNoteFromDirectIndex(note: Note) {
    val name = note.noteNameLowercase
    val list = rawLogic.getFromDirectIndex(name)

    val wasRemoved = list?.remove(note)

    if (wasRemoved == false) {
      unexpectedSignaller.signalUnexpectedCaseDuringDeletion(
        DeletionUnexpectedCase.NOTE_NOT_REMOVED_IN_DIRECT_INDEX_AFTER_BEING_FOUND,
        note.filePath,
      )
    }

    if (list != null && list.isEmpty()) {
      // If there are no other notes with this name, remove the key.
      rawLogic.removeListFromDirectIdx(name)
    }
  }

  /**
   * Helper to remove a note from `childrenIdxFromLowercase`.
   * This means removing it from its parent's child list, if any.
   */
  private suspend fun removeNoteFromChildrenIndex(note: Note) {
    val parentName = note.parentNoteNameLowercase

    if (!parentName.isNullOrEmpty()) {
      val childList = rawLogic.getFromChildIndex(parentName)

      if (childList.isNullOrEmpty()) {
        unexpectedSignaller.signalUnexpectedCaseDuringDeletion(
          DeletionUnexpectedCase.PARENT_OF_NON_TOP_LEVEL_NOTE_NOT_FOUND_IN_CHILDREN_INDEX,
          note.filePath,
        )
      }

      val wasRemoved = childList?.remove(note)

      if (wasRemoved == false) {
        unexpectedSignaller.signalUnexpectedCaseDuringDeletion(
          DeletionUnexpectedCase.NON_TOP_LEVEL_NOTE_NOT_FOUND_IN_CHILDREN_INDEX_LIST,
          note.filePath,
        )
      }

      if (childList != null && childList.isEmpty()) {
        // Clean up the children index by removing the key if there are no other children.
        rawLogic.removeListFromChildIndex(parentName)
      }
    }
    // If there isn't a parent name then this a top level note, and we
    // don't need to do anything.
  }
}

enum class DeletionUnexpectedCase {
  /** [Unexpected NOTE_NOT_FOUND during Deletion](thorg://notes/j8wlky3b98eikevll95g1rq) */
  NOTE_NOT_FOUND_IN_DIRECT_INDEX,

  PARENT_OF_NON_TOP_LEVEL_NOTE_NOT_FOUND_IN_CHILDREN_INDEX,
  NON_TOP_LEVEL_NOTE_NOT_FOUND_IN_CHILDREN_INDEX_LIST,
  PARENT_OF_NON_TOP_LEVEL_NOTE_NOT_FOUND_IN_DIRECT_INDEX,
  FOUND_STUB_NEXT_TO_REAL_NOTE,

  /** If we have found the note but for some reason were not able to remove it. */
  NOTE_NOT_REMOVED_IN_DIRECT_INDEX_AFTER_BEING_FOUND,
}
