package com.thorg.serverClient.noteClient

import com.thorg.server.controller.thorg.api.GetNotePreviewsOperations
import com.thorg.server.controller.thorg.api.GetNotesOperations
import io.micronaut.http.client.annotation.Client

/**
 * Interface to define the client for calling the byExactName endpoint
 */
@Client(com.thorg.serverInterface.ThorgServerConstants.UrlPath.Notes.Get.PATH)
interface GetClientNotes : GetNotesOperations

@Client(com.thorg.serverInterface.ThorgServerConstants.UrlPath.NotePreviews.Get.PATH)
interface GetNoteClientNotePreviews : GetNotePreviewsOperations
