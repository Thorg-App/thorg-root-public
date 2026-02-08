package com.thorg.testsetup.mocks

import com.asgard.core.file.FilePath
import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.AddedStub
import com.thorg.core.index.nameIndex.DeletedStub
import com.thorg.core.index.nameIndex.NameIndexUpdateResult
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.index.nameIndex.NoteNameIndexSize
import com.thorg.core.index.nameIndex.StubChanges

/**
 * Minimal fake [NoteNameIndex] for unit tests.
 *
 * All methods except [notesForName] return safe no-op defaults.
 * Supply a [notesForNameLookup] lambda to control name-based lookup behavior.
 *
 * @param notesForNameLookup Returns notes for a given lowercase note name.
 *        Defaults to always returning an empty list.
 */
class FakeNoteNameIndex(
    private val notesForNameLookup: suspend (noteNameLowercase: String) -> List<Note> = { emptyList() },
) : NoteNameIndex {

    /**
     * Convenience constructor for the common case: a static map of name -> notes.
     */
    constructor(notesByName: Map<String, List<Note>>) : this(
        notesForNameLookup = { noteNameLowercase -> notesByName[noteNameLowercase] ?: emptyList() },
    )

    override suspend fun notesForName(noteNameLowercase: String): List<Note> =
        notesForNameLookup(noteNameLowercase)

    override suspend fun childrenOf(note: Note): List<Note> = emptyList()

    override suspend fun childrenOf(fullSegmentNoteNameCaseInsensitive: String): List<Note> = emptyList()

    override suspend fun parentsOf(note: Note): List<Note> = emptyList()

    override suspend fun ancestorsAndMe(note: Note): List<Note> = listOf(note)

    override suspend fun descendantsOf(note: Note): List<Note> = emptyList()

    override suspend fun size(): NoteNameIndexSize = NoteNameIndexSize(directIdxSize = 0, childIdxSize = 0)

    override suspend fun updateIndexWithNotes(
        addedOrModifiedNotes: List<Note>,
        deletedNotePaths: List<FilePath>,
    ): NameIndexUpdateResult =
        NameIndexUpdateResult(
            stubChanges = StubChanges(addedStubs = emptyList<AddedStub>(), deletedStubs = emptyList<DeletedStub>()),
        )

    override suspend fun dumpDebugStateAsJson(): String = "{}"
}
