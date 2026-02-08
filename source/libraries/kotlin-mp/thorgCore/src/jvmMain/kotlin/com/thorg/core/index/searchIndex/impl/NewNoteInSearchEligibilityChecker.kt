package com.thorg.core.index.searchIndex.impl

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.index.searchIndex.SimpleSearchRequest
import com.thorg.core.kernel.logic.noteCreation.IsNoteEligibleForCreationLogic
import com.thorg.core.kernel.logic.noteCreation.IsNoteEligibleForCreationRequest
import com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityApiReply
import com.thorg.core.noteName.NoteNameUtil

/**
 * As part of [Create new note: As Part of Search](thorg://notes/swzw5eczjh6id0os3ks4wh0)
 * this class is responsible for checking whether search request is eligible
 * for creating a new note.
 *
 * Delegates to [IsNoteEligibleForCreationLogic] for the actual eligibility checks (DRY).
 * */
@AnchorPoint("anchor_point.gZBjlBz9TLUtZ0rKYsAvmzQf.E")
class NewNoteInSearchEligibilityChecker(
  private val eligibilityLogic: IsNoteEligibleForCreationLogic,
) {
  /**
   * Checks whether this search request is eligible for 'create new note' option to
   * show up in the search dialog.
   *
   * @return Full eligibility result with reason if not eligible
   */
  suspend fun checkEligibility(simpleSearchRequest: SimpleSearchRequest): NoteCreationEligibilityApiReply {
    val noteName = NoteNameUtil.searchStringToNoteName(simpleSearchRequest.originalSearchRequest.searchString)
    val request = IsNoteEligibleForCreationRequest(noteName)
    val result = eligibilityLogic.checkEligibility(request)
    return NoteCreationEligibilityApiReply.from(result, noteName)
  }
}
