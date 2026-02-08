package com.thorg.core.index.nameIndex.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.annotation.VisibleForTesting
import com.asgard.core.file.FilePath
import com.asgard.core.out.OutFactory
import com.asgard.core.util.verifyInNonReleaseIsLowercase
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.NoteSupportProvidersWithoutNameIndex
import com.thorg.core.index.nameIndex.NameIndexUpdateResult
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.index.nameIndex.NoteNameIndexSize
import com.thorg.core.index.nameIndex.StubChanges
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * [NoteNameIndex](thorg://notes/5oycwc2vuh3kbozkbjeogeg)
 *
 * Refer to [[NoteNameIndex]] for documentation.
 * */
@ThreadSafe("Uses mutex on all public methods to ensure thread safety.")
@AnchorPoint("anchor_point.Va9TJFI9mtvhDd9Jkqn9a92R")
class NoteNameIndexImpl private constructor(
  outFactory: OutFactory,
  noteSupportProvidersWithoutNameIndex: NoteSupportProvidersWithoutNameIndex,
) : NoteNameIndex {
  /**
   * We will pass this [[Out]] instance to logger and signaller as [[Logger]]
   * and [[NoteNameIndexUnexpectedSignaller]] are deeper implementation details of
   * [[NoteNameIndexImpl]]. */
  private val out = outFactory.getOutForClass(NoteNameIndexImpl::class)
  private val mutex = Mutex()
  private val logger = Logger(out)
  private val rawLogic =
    RawLogic(
      NameToNoteListMapImpl(),
      NameToNoteListMapImpl(),
      logger,
      NoteSupportProviders.create(
        this,
        noteSupportProvidersWithoutNameIndex,
      ),
    )
  private val unexpectedSignaller = NoteNameIndexUnexpectedSignaller(out)
  private val deletionLogic =
    DeletionLogic(
      rawLogic,
      unexpectedSignaller,
      outFactory,
    )
  private val addModifyLogic =
    AddedOrModifiedLogic(
      rawLogic,
      unexpectedSignaller,
      AdditionLogic(
        rawLogic,
      ),
      UpdateLogic(
        rawLogic,
        logger,
      ),
    )

  companion object {
    fun standard(
      outFactory: OutFactory,
      noteSupportProvidersWithoutNameIndex: NoteSupportProvidersWithoutNameIndex,
    ): NoteNameIndexImpl =
      NoteNameIndexImpl(
        outFactory,
        noteSupportProvidersWithoutNameIndex,
      )
  }

  override suspend fun notesForName(noteNameLowercase: String): List<Note> {
    verifyInNonReleaseIsLowercase(noteNameLowercase)

    return mutex.withLock {
      getNotesFor(noteNameLowercase)
    }
  }

  override suspend fun childrenOf(note: Note): List<Note> =
    mutex.withLock {
      rawLogic.getFromChildIndex(note.noteNameLowercase) ?: emptyList()
    }

  override suspend fun childrenOf(fullSegmentNoteNameCaseInsensitive: String): List<Note> =
    mutex.withLock {
      rawLogic.getFromChildIndex(fullSegmentNoteNameCaseInsensitive.lowercase()) ?: emptyList()
    }

  override suspend fun parentsOf(note: Note): List<Note> =
    mutex.withLock {
      getNotesFor(note.parentNoteNameLowercase)
    }


  override suspend fun ancestorsAndMe(note: Note): List<Note> =
    mutex.withLock {
      buildAncestorChain(note)
    }

  private fun buildAncestorChain(note: Note): List<Note> {
    val result = mutableListOf<Note>()
    var current: Note? = note

    while (current != null) {
      result.add(0, current) // Prepend to get root-first order
      // Pick parent from same vault if available for consistency
      val parents = getNotesFor(current.parentNoteNameLowercase)
      current = parents.find { it.vault == note.vault } ?: parents.firstOrNull()
    }

    return result
  }

  override suspend fun descendantsOf(note: Note): List<Note> =
    mutex.withLock {
      collectDescendants(note)
    }

  private fun collectDescendants(note: Note): List<Note> {
    val result = mutableListOf<Note>()
    val worklist = ArrayDeque<Note>()

    // Seed with immediate children
    rawLogic.getFromChildIndex(note.noteNameLowercase)?.let { worklist.addAll(it) }

    while (worklist.isNotEmpty()) {
      val current = worklist.removeFirst()
      result.add(current)
      rawLogic.getFromChildIndex(current.noteNameLowercase)?.let { worklist.addAll(it) }
    }

    return result
  }

  override suspend fun size(): NoteNameIndexSize =
    mutex.withLock {
      rawLogic.size()
    }

  override suspend fun updateIndexWithNotes(
    addedOrModifiedNotes: List<Note>,
    deletedNotePaths: List<FilePath>,
  ): NameIndexUpdateResult =
    mutex.withLock {
      logger.logDebugUpdateNoteNameIndexCalled(
        addedOrModifiedNotes,
        deletedNotePaths,
      )

      val deletionStubChanges = deletionLogic.depopulateNoteNameIndex(deletedNotePaths)
      val additionStubChanges = addModifyLogic.processAddedOrModified(addedOrModifiedNotes)

      NameIndexUpdateResult(
        stubChanges =
          StubChanges(
            addedStubs = deletionStubChanges.addedStubs + additionStubChanges.addedStubs,
            deletedStubs = deletionStubChanges.deletedStubs + additionStubChanges.deletedStubs,
          ),
      )
    }

  /** Function to give access to give access from tests to internal state of this object. */
  @VisibleForTesting
  fun getIndexStateForDev(): NoteNameIndexStateForDev = rawLogic.getIndexStateForDev()

  private fun getNotesFor(noteNameLowercase: String?): List<Note> = rawLogic.getFromDirectIndex(noteNameLowercase) ?: emptyList()

  override suspend fun dumpDebugStateAsJson(): String = rawLogic.dumpDebugStateAsJson()
}
