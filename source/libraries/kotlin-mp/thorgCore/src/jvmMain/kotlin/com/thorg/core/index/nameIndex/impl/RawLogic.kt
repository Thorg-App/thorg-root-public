package com.thorg.core.index.nameIndex.impl

import com.asgard.core.serialization.AsgardDebugStateDumpable
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.impl.StubNoteImpl
import com.thorg.core.data.extensions.containsByFilePath
import com.thorg.core.data.extensions.doesFilePathMatch
import com.thorg.core.index.nameIndex.NameToNoteListMap
import com.thorg.core.index.nameIndex.NoteNameIndexSize
import com.thorg.core.util.dev.DebugDumpableCollector

internal class RawLogic(
  /**
   * Index: Maps from lowercase note name to a list of notes that have this name.
   *
   * This index will include stub notes ([[ThorgDocNoteId.NoteStub]]) if they exist.
   *
   * Related Doc: [[ThorgDocNoteId.NoteName]] */
  private val directIdxFromLowercase: NameToNoteListMap,
  /**
   * Index: Maps from lowercase note name to a list notes that are deemed as children.
   *
   * This index will include stub notes ([[ThorgDocNoteId.NoteStub]]) if they exist.
   *
   * Related Doc: [[ThorgDocNoteId.NoteName]], [[ThorgDocNoteId.NoteChildren]]
   *  */
  private val childrenIdxFromLowercase: NameToNoteListMap,
  private val logger: Logger,
  /** Used when we create new stubs. */
  private val noteSupportProviders: NoteSupportProviders,
) : AsgardDebugStateDumpable {
  fun isInDirectIdx(note: Note): Boolean {
    val directIdxNotes = directIdxFromLowercase.get(note.noteNameLowercase)

    if (directIdxNotes.isNullOrEmpty()) {
      return false
    }

    return directIdxNotes.containsByFilePath(note)
  }

  fun putIntoDirectIdx(
    noteNameLowercase: String,
    list: MutableList<Note>,
  ) {
    directIdxFromLowercase.put(noteNameLowercase, list)
  }

  fun putIntoChildIdx(
    parentLowercase: String,
    childrenList: MutableList<Note>,
  ) {
    childrenIdxFromLowercase.put(parentLowercase, childrenList)
  }

  suspend fun replaceInList(
    list: MutableList<Note>,
    note: Note,
    typeOfList: String,
  ) {
    logger.logErrorIfCannotFindFilePathDuringUpdate(list, note, typeOfList)

    list.removeAll { it.doesFilePathMatch(note) }
    list.add(note)
  }

  /** Get the direct notes if they exist for the given note name. */
  fun getFromDirectIndex(lowercaseNoteName: String?): MutableList<Note>? = directIdxFromLowercase.get(lowercaseNoteName)

  /** Get the children for the given parent name. */
  fun getFromChildIndex(parentLowercaseNoteName: String?): MutableList<Note>? = childrenIdxFromLowercase.get(parentLowercaseNoteName)

  fun addToDirectIdx(newNotes: List<Note>) {
    // Go through each name, add as list if it doesn't exist
    // if it does exist then add to the list.
    newNotes.forEach { note ->
      addToDirectIdx(note)
    }
  }

  fun addToDirectIdx(note: Note) {
    registerInNameIndex(directIdxFromLowercase, note.noteNameLowercase, note)
  }

  fun registerAsChildIfParentExists(note: Note) {
    note.parentNoteNameLowercase?.let { parentNoteNameLowercase ->
      registerChild(parentNoteNameLowercase, note)
    }
  }

  fun createStub(
    noteNameLowercase: String,
    vault: Vault,
  ): Note =
    StubNoteImpl.create(
      noteNameLowercase,
      vault,
      noteSupportProviders,
    )

  fun registerChild(
    parentNoteNameLowercase: String,
    childNote: Note,
  ) {
    registerInNameIndex(
      childrenIdxFromLowercase,
      parentNoteNameLowercase,
      childNote,
    )
  }

  internal fun getIndexStateForDev(): NoteNameIndexStateForDev =
    NoteNameIndexStateForDev(
      directIdxFromLowercase as NameToNoteListMapImpl,
      childrenIdxFromLowercase as NameToNoteListMapImpl,
      directIdxFromLowercase.valuesFlattened().filter { it.isStub }.toMutableSet(),
    )

  private fun registerInNameIndex(
    nameIndex: NameToNoteListMap,
    noteNameLowercase: String,
    note: Note,
  ) {
    // Performance note: This is on critical path of app initialization. Hence, we are using
    // mutable list when creating indexes instead of re-creating the list (immutable approach).
    val notes = nameIndex.getOrPut(noteNameLowercase, mutableListOf())
    notes.add(note)
  }

  fun removeListFromDirectIdx(name: String) {
    directIdxFromLowercase.remove(name)
  }

  fun removeListFromChildIndex(parentName: String) {
    childrenIdxFromLowercase.remove(parentName)
  }

  fun size(): NoteNameIndexSize =
    NoteNameIndexSize(
      directIdxFromLowercase.size(),
      childrenIdxFromLowercase.size(),
    )

  override suspend fun dumpDebugStateAsJson(): String {
    val collector = DebugDumpableCollector()

    collector.add("directIdxFromLowercase", directIdxFromLowercase)
    collector.add("childrenIdxFromLowercase", childrenIdxFromLowercase)

    return collector.dumpDebugStateAsJson()
  }
}

/** Index state exposed for development and testability, this should
 * NOT be visible at the interface level.  */
data class NoteNameIndexStateForDev(
  val directIdxFromLowercase: NameToNoteListMapImpl,
  val childrenIdxFromLowercase: NameToNoteListMapImpl,
  val stubNotes: MutableSet<Note>,
)
