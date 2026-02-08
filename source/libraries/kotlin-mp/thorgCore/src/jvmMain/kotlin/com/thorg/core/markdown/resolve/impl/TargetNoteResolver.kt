package com.thorg.core.markdown.resolve.impl

import com.thorg.core.data.core.NoteId
import com.thorg.core.index.nameIndex.VaultAwareNoteNameIndex
import com.thorg.core.markdown.parse.data.ParsedNoteLink

class TargetNoteResolver(
  private val vaultAwareNoteNameIndex: VaultAwareNoteNameIndex,
) {
  suspend fun getTargetNoteIds(
    originNoteId: NoteId,
    parsedNoteLink: ParsedNoteLink,
  ): Set<NoteId> =
    (
      if (parsedNoteLink.pointsToAnchorlessLowercase.isEmpty()) {
        whenLinkDoesNotHavePointsTo(originNoteId, parsedNoteLink)
      } else {
        whenLinkHasPointsTo(parsedNoteLink)
      }
    )

  private fun whenLinkDoesNotHavePointsTo(
    originNoteId: NoteId,
    parsedNoteLink: ParsedNoteLink,
  ): Set<NoteId> =
    if (parsedNoteLink.anchor != null) {
      setOf(originNoteId)
    } else {
      emptySet()
    }

  private suspend fun whenLinkHasPointsTo(parsedNoteLink: ParsedNoteLink): Set<NoteId> =
    vaultAwareNoteNameIndex
      .notesForName(
        parsedNoteLink.noteNameLowercase,
        parsedNoteLink.vaultNameLowercase,
      ).map { it.id }
      .toSet()
}
