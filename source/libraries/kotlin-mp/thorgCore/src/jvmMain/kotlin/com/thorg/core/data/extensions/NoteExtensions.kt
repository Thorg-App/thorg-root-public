package com.thorg.core.data.extensions

import com.thorg.core.data.core.Note
import com.thorg.core.data.extensions.impl.TraverserUtil
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.markdown.format.data.Link
import com.thorg.core.markdown.parse.data.ParsedNoteLink

fun Note.doesFilePathMatch(note2: Note): Boolean = this.fullFilePathStr == note2.fullFilePathStr

suspend fun Note.embeddedTargetNotes(noteIdIndex: NoteIdIndex): List<Note> =
  this
    .outgoingLinks()
    .filter { it.isResolved && it.isEmbed }
    .map { it.directTargets.notes(noteIdIndex) }
    .flatten()

suspend fun Note.descendentIdsIncludingSelf() = TraverserUtil.collectDescendentIdsIncludingSelf(this)

fun Note.toLinkString(
  linkType: ParsedNoteLink.Type = Link.DEFAULT_LINK_TYPE,
  isVaultLess: Boolean = Link.DEFAULT_IS_VAULT_LESS,
): String =
  Link
    .linkingToNote(
      this,
      linkType,
      isVaultLess,
    ).value
