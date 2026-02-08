package com.thorg.core.kernel.internalApi

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.kernel.data.internalApi.note.creation.CreateNoteRequest
import com.thorg.core.kernel.data.internalApi.note.creation.GetSortedVaultsForNoteCreationRequest

/**
 * [NoteCreationAPI](thorg://notes/lo8ie93hmghrr2itlv5piwj)
 *
 *
 * API methods that will be used during note creation.

 * See also [com.thorg.core.index.searchIndex.impl.NewNoteInSearchEligibilityChecker]
 * that determines whether note is eligible for creation.
 * */
@AnchorPoint("anchor_point.UjGwYi0ZIpEk6Xla1Qez6X14.E")
interface NoteCreationAPI {
  /**
   * [createNote](thorg://notes/dci6l03qhgrymix464cfy0v)
   *
   * Creates a new note in the specified vault.
   *
   * @param createNoteRequest Request containing note name and vault path
   * @return The newly created Note
   * @throws com.thorg.core.exception.VaultNotFoundException if the vault path does not correspond to a registered vault
   * @throws com.thorg.core.exception.NoteCreationFailedException if the note cannot be created (e.g., file already exists)
   */
  @AnchorPoint("anchor_point.oguTJ9dZvETCHEjzmwYceyWb.E")
  suspend fun createNote(createNoteRequest: CreateNoteRequest): Note

  /** [getSortedVaultForCreation](thorg://notes/zgjefbvb6hf3d3nwh7jwtab) */
  @AnchorPoint("anchor_point.a0KlNdn2vsn660thnCQV0yQM.E")
  suspend fun getSortedVaultForCreation(request: GetSortedVaultsForNoteCreationRequest): List<Vault>
}