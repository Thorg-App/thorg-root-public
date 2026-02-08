package com.thorg.serverInterface.data.request.vsc

import io.micronaut.core.annotation.Introspected
import io.micronaut.serde.annotation.Serdeable

/**
 * API request for wiki link resolution.
 *
 * @property target The wiki link target name to resolve (e.g., "my-note").
 * @property alias Optional display alias from the wiki link. Does NOT affect lookup.
 * @property selectedNoteId When provided, filters results to only the note with this ID.
 */
@Serdeable
@Introspected
data class WikiLinkResolverApiRequest(
    val target: String,
    val alias: String? = null,
    val selectedNoteId: String? = null,
)
