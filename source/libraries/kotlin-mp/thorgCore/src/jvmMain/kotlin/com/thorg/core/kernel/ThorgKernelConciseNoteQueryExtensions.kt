package com.thorg.core.kernel

import com.thorg.core.data.core.Note
import com.thorg.core.data.request.LookupRequestUI
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.response.SearchReply

/** Get notes by name.
 *
 *  This will return notes that have exact name matches (case-insensitive). */
suspend fun ThorgKernel.byName(noteName: String): List<Note> = workspace().noteNameIndex().notesForName(noteName.lowercase())

suspend fun ThorgKernel.search(searchRequest: SimpleSearchRequestUI): SearchReply = workspace().searchProcessor().search(searchRequest)

suspend fun ThorgKernel.lookup(lookupRequest: LookupRequestUI) = workspace().searchProcessor().lookupIgnoreCase(lookupRequest)
