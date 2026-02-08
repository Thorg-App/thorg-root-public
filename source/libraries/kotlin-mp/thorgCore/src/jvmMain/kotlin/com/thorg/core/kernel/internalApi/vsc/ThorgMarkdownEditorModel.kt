package com.thorg.core.kernel.internalApi.vsc

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.kernel.data.internalApi.vsc.MarkdownEditorChangeResult
import com.thorg.core.shared.vsc.MarkdownNativeEditorChangeApiRequest
import com.thorg.core.shared.vsc.MarkdownThorgWYSIWYGEditorChangeApiRequest

/**
 * [ThorgMarkdownEditorModel](thorg://notes/l40oygomq3vhfe2vdr5l2aas9)
 *
 * Model for synchronizing markdown content between editors.
 *
 * Owns echo detection for BOTH directions (native editor and webview).
 * Uses shared echo cache to prevent infinite update loops.
 *
 * ## Contract
 *
 * Webview clients SHOULD NOT send echoes (only user-initiated changes).
 * However, defensive echo detection is still applied for both directions.
 *
 * ## Flow
 *
 * 1. Validate file path is within a registered vault
 * 2. Compute content hash (Murmur3-128 of markdown + frontmatterJson)
 * 3. Check echo cache - if echo, return [MarkdownEditorChangeResult.DroppedAsEcho]
 * 4. Write to disk via NoteMutator (for webview origin only)
 * 5. Emit MarkdownContentChangedEvent via EventSystem
 * 6. Return [MarkdownEditorChangeResult.Processed]
 *
 * ## Two Entry Points
 *
 * The model has two methods corresponding to the two editor types:
 * - [handleChangeFromNative]: Accepts full document, parses frontmatter, may return MALFORMED
 * - [handleChangeFromWebview]: Accepts pre-split content, no parsing needed
 *
 * Exposed through controller API: ref.anchor_point.NYpwnS0AVUhIgjnqk2U3lGv0.E
 */
@AnchorPoint("anchor_point.zRaloDbQbPVuUIxn9gx3oxDi.E")
interface ThorgMarkdownEditorModel {
    /**
     * Handle a markdown change from the native VSCode text editor.
     *
     * Parses the full document to extract frontmatter and markdown body.
     * May return [MarkdownEditorChangeResult.Malformed] if frontmatter YAML is invalid.
     *
     * @param request The API request containing full document content.
     * @param origin The editor origin (defaults to NativeEditor).
     * @return The result of processing the change.
     */
    suspend fun handleChangeFromNative(
        request: MarkdownNativeEditorChangeApiRequest,
        origin: MarkdownChangeOrigin = MarkdownChangeOrigin.NativeEditor,
    ): MarkdownEditorChangeResult

    /**
     * Handle a markdown change from the Thorg WYSIWYG webview editor.
     *
     * Accepts pre-split content (markdown body + frontmatterJson).
     * Never returns [MarkdownEditorChangeResult.Malformed] since content is already parsed.
     *
     * Writes to disk and broadcasts to native editor via SSE.
     *
     * @param request The API request containing markdown and frontmatter JSON.
     * @param origin The editor origin (defaults to WebviewEditor).
     * @return The result of processing the change.
     */
    suspend fun handleChangeFromWebview(
        request: MarkdownThorgWYSIWYGEditorChangeApiRequest,
        origin: MarkdownChangeOrigin = MarkdownChangeOrigin.WebviewEditor,
    ): MarkdownEditorChangeResult
}
