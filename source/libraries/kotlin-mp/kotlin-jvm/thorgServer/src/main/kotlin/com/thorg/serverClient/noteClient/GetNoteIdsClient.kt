package com.thorg.serverClient.noteClient

import com.thorg.server.controller.thorg.api.NoteIdOperations
import io.micronaut.http.client.annotation.Client

@Client(com.thorg.serverInterface.ThorgServerConstants.UrlPath.Notes.Id.PATH)
interface GetNoteIdsClient : NoteIdOperations
