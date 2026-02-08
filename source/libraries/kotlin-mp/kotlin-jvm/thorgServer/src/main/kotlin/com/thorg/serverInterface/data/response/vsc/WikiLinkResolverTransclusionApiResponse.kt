package com.thorg.serverInterface.data.response.vsc

import com.thorg.core.kernel.internalApi.vsc.WikiLinkResolvedTransclusion
import io.micronaut.serde.annotation.Serdeable

/**
 * API response containing resolved wiki link transclusion content.
 *
 * @property items Resolved notes with metadata and raw markdown content.
 */
@Serdeable
data class WikiLinkResolverTransclusionApiResponse(
    val items: List<WikiLinkResolvedTransclusionApiItem>,
)

/**
 * Single resolved note item in a transclusion response.
 */
@Serdeable
data class WikiLinkResolvedTransclusionApiItem(
    val title: String,
    val id: String,
    val vaultName: String,
    val path: String,
    val rawMarkdownWithoutFrontmatter: String,
)

/** Maps a list of domain [WikiLinkResolvedTransclusion] to the API response. */
fun List<WikiLinkResolvedTransclusion>.toTransclusionApiResponse(): WikiLinkResolverTransclusionApiResponse =
    WikiLinkResolverTransclusionApiResponse(
        items = map { transclusion ->
            WikiLinkResolvedTransclusionApiItem(
                title = transclusion.note.title,
                id = transclusion.note.id,
                vaultName = transclusion.note.vaultName,
                path = transclusion.note.path,
                rawMarkdownWithoutFrontmatter = transclusion.rawMarkdownWithoutFrontmatter,
            )
        }
    )
