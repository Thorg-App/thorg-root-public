package com.thorg.serverInterface.data.response.vsc

import com.thorg.core.kernel.internalApi.vsc.WikiLinkResolvedNote
import io.micronaut.serde.annotation.Serdeable

/**
 * API response containing resolved wiki link metadata.
 *
 * @property items Resolved notes matching the wiki link target.
 */
@Serdeable
data class WikiLinkResolverMetadataApiResponse(
    val items: List<WikiLinkResolvedNoteApiItem>,
)

/**
 * Single resolved note item in a metadata response.
 */
@Serdeable
data class WikiLinkResolvedNoteApiItem(
    val title: String,
    val id: String,
    val vaultName: String,
    val path: String,
)

/** Maps a list of domain [WikiLinkResolvedNote] to the API response. */
fun List<WikiLinkResolvedNote>.toMetadataApiResponse(): WikiLinkResolverMetadataApiResponse =
    WikiLinkResolverMetadataApiResponse(
        items = map { note ->
            WikiLinkResolvedNoteApiItem(
                title = note.title,
                id = note.id,
                vaultName = note.vaultName,
                path = note.path,
            )
        }
    )
