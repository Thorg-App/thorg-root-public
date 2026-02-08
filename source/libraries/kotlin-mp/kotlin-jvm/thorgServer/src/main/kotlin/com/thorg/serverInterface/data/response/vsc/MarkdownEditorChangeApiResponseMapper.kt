package com.thorg.serverInterface.data.response.vsc

import com.thorg.core.kernel.data.internalApi.vsc.MarkdownEditorChangeResult
import com.thorg.core.shared.vsc.NativeEditorChangeApiResponse
import com.thorg.core.shared.vsc.NativeEditorChangeStatus
import com.thorg.core.shared.vsc.WebviewEditorChangeApiResponse
import com.thorg.core.shared.vsc.WebviewEditorChangeStatus

/**
 * Converts internal result to API response for native editor changes.
 *
 * Native editor changes can return any status including frontmatter-related errors.
 */
fun MarkdownEditorChangeResult.toNativeEditorApiResponse(): NativeEditorChangeApiResponse =
    when (this) {
        is MarkdownEditorChangeResult.Processed ->
            NativeEditorChangeApiResponse(
                status = NativeEditorChangeStatus.PROCESSED,
                message = "Change processed successfully",
            )
        is MarkdownEditorChangeResult.DroppedAsEcho ->
            NativeEditorChangeApiResponse(
                status = NativeEditorChangeStatus.DROPPED_AS_ECHO,
                message = "Change dropped as echo (same content recently sent)",
            )
        is MarkdownEditorChangeResult.ValidationError ->
            NativeEditorChangeApiResponse(
                status = NativeEditorChangeStatus.VALIDATION_ERROR,
                message = reason,
            )
        is MarkdownEditorChangeResult.Malformed ->
            NativeEditorChangeApiResponse(
                status = NativeEditorChangeStatus.MALFORMED,
                message = reason,
            )
        is MarkdownEditorChangeResult.FrontmatterNotPresent ->
            NativeEditorChangeApiResponse(
                status = NativeEditorChangeStatus.FRONTMATTER_NOT_PRESENT,
                message = "Document is missing frontmatter",
            )
        is MarkdownEditorChangeResult.FrontmatterMissingId ->
            NativeEditorChangeApiResponse(
                status = NativeEditorChangeStatus.FRONTMATTER_MISSING_ID,
                message = "Frontmatter is missing required 'id' field",
            )
    }

/**
 * Converts internal result to API response for webview editor changes.
 *
 * Webview editor changes can only return shared statuses (no frontmatter errors).
 * The type system ensures compile-time safety - only valid statuses can be returned.
 *
 * @throws IllegalStateException if called with a native-only result type
 *         (indicates a bug - webview should never produce these results)
 */
fun MarkdownEditorChangeResult.toWebviewEditorApiResponse(): WebviewEditorChangeApiResponse =
    when (this) {
        is MarkdownEditorChangeResult.Processed ->
            WebviewEditorChangeApiResponse(
                status = WebviewEditorChangeStatus.PROCESSED,
                message = "Change processed successfully",
            )
        is MarkdownEditorChangeResult.DroppedAsEcho ->
            WebviewEditorChangeApiResponse(
                status = WebviewEditorChangeStatus.DROPPED_AS_ECHO,
                message = "Change dropped as echo (same content recently sent)",
            )
        is MarkdownEditorChangeResult.ValidationError ->
            WebviewEditorChangeApiResponse(
                status = WebviewEditorChangeStatus.VALIDATION_ERROR,
                message = reason,
            )
        // Native-only results should never occur for webview changes
        is MarkdownEditorChangeResult.Malformed,
        is MarkdownEditorChangeResult.FrontmatterNotPresent,
        is MarkdownEditorChangeResult.FrontmatterMissingId ->
            error("Bug: webview editor changes should never produce ${this::class.simpleName}")
    }
