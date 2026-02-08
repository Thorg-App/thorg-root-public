package com.thorg.core.kernel.impl.internalApi.vsc

import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.kernel.internalApi.vsc.WikiLinkResolvedNote
import com.thorg.core.kernel.internalApi.vsc.WikiLinkResolvedTransclusion
import com.thorg.core.kernel.internalApi.vsc.WikiLinkResolverModel

/**
 * Implementation of [WikiLinkResolverModel].
 *
 * Uses [NoteNameIndex] for name-based lookup and maps [Note] objects
 * to domain result types.
 */
class WikiLinkResolverModelImpl(
    private val noteNameIndex: NoteNameIndex,
) : WikiLinkResolverModel {

    override suspend fun getMetadataForWikiLink(
        target: String,
        selectedNoteId: String?,
    ): List<WikiLinkResolvedNote> =
        resolveNotes(target, selectedNoteId).map { it.toResolvedNote() }

    override suspend fun getTransclusionContent(
        target: String,
        selectedNoteId: String?,
    ): List<WikiLinkResolvedTransclusion> =
        resolveNotes(target, selectedNoteId).map { note ->
            WikiLinkResolvedTransclusion(
                note = note.toResolvedNote(),
                rawMarkdownWithoutFrontmatter = note.markdownContentRaw(),
            )
        }

    private fun Note.toResolvedNote(): WikiLinkResolvedNote =
        WikiLinkResolvedNote(
            title = title,
            id = id,
            vaultName = vault.name,
            path = fullFilePathStr,
        )

    /**
     * Shared lookup + filter logic for both methods.
     *
     * Looks up notes by target name (case-insensitive), then optionally
     * filters to only the note matching [selectedNoteId].
     */
    private suspend fun resolveNotes(
        target: String,
        selectedNoteId: String?,
    ): List<Note> {
        val notes = noteNameIndex.notesForName(target.lowercase())
        return if (selectedNoteId != null) {
            notes.filter { it.id == selectedNoteId }
        } else {
            notes
        }
    }
}
