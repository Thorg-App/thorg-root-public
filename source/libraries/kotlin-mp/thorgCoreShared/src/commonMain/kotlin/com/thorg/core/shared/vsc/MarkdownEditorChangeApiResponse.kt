package com.thorg.core.shared.vsc

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Status codes for webview editor change responses.
 *
 * Webview sends pre-parsed content, so frontmatter validation errors cannot occur.
 * These are the only valid statuses for webview-originated changes.
 */
@OmniExport
@Serializable
enum class WebviewEditorChangeStatus {
    @SerialName("processed")
    PROCESSED,

    @SerialName("dropped_as_echo")
    DROPPED_AS_ECHO,

    @SerialName("validation_error")
    VALIDATION_ERROR,
}

/**
 * Status codes for native editor change responses.
 *
 * Native editor sends raw document content that requires parsing,
 * so additional frontmatter-related error statuses are possible.
 */
@OmniExport
@Serializable
enum class NativeEditorChangeStatus {
    // Shared statuses (same as WebviewEditorChangeStatus)
    @SerialName("processed")
    PROCESSED,

    @SerialName("dropped_as_echo")
    DROPPED_AS_ECHO,

    @SerialName("validation_error")
    VALIDATION_ERROR,

    // Native-only statuses (frontmatter parsing/validation errors)

    /** Note has malformed frontmatter YAML that prevents WYSIWYG editing */
    @SerialName("malformed")
    MALFORMED,

    /** Document is missing frontmatter entirely */
    @SerialName("frontmatter_not_present")
    FRONTMATTER_NOT_PRESENT,

    /** Frontmatter is present but missing required 'id' field (or 'id' is blank) */
    @SerialName("frontmatter_missing_id")
    FRONTMATTER_MISSING_ID,
}

/**
 * API response for native editor change events.
 *
 * Native editor sends raw document content requiring frontmatter parsing,
 * so responses may include frontmatter-related error statuses.
 */
@OmniExport
@Serializable
data class NativeEditorChangeApiResponse(
    val status: NativeEditorChangeStatus,
    /** Human-readable message describing the outcome */
    val message: String,
)

/**
 * API response for webview editor change events.
 *
 * Webview sends pre-parsed content (markdown + frontmatter JSON),
 * so frontmatter validation errors are not possible.
 */
@OmniExport
@Serializable
data class WebviewEditorChangeApiResponse(
    val status: WebviewEditorChangeStatus,
    /** Human-readable message describing the outcome */
    val message: String,
)
