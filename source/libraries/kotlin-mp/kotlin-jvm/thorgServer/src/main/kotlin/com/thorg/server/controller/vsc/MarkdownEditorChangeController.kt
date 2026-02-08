package com.thorg.server.controller.vsc

import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.shared.vsc.MarkdownNativeEditorChangeApiRequest
import com.thorg.core.shared.vsc.MarkdownThorgWYSIWYGEditorChangeApiRequest
import com.thorg.core.shared.vsc.NativeEditorChangeApiResponse
import com.thorg.core.shared.vsc.WebviewEditorChangeApiResponse
import com.thorg.server.context.withRequestContext
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.response.vsc.toNativeEditorApiResponse
import com.thorg.serverInterface.data.response.vsc.toWebviewEditorApiResponse
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post

/**
 * Controller for handling markdown editor synchronization between native VSCode
 * editor and WYSIWYG webview editor.
 *
 * Two endpoints handle different request formats:
 * - Native editor sends complete document content
 * - WYSIWYG editor sends pre-split content (markdown + frontmatter JSON)
 *
 * @AnchorPoint("anchor_point.NYpwnS0AVUhIgjnqk2U3lGv0.E")
 */
@Controller(ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.PATH)
class MarkdownEditorChangeController(
    private val thorgKernel: ThorgKernel,
    outFactory: OutFactory,
) {
    private val out: Out = outFactory.getOutForClass(MarkdownEditorChangeController::class)

    /**
     * Handle markdown changes from the native VSCode text editor.
     *
     * Parses the full document to extract frontmatter and markdown body.
     * Broadcasts to WYSIWYG webview via SSE. VSCode handles disk persistence.
     *
     * Response may include frontmatter-related error statuses (MALFORMED,
     * FRONTMATTER_NOT_PRESENT, FRONTMATTER_MISSING_ID) since native editor
     * sends raw document content that requires parsing.
     */
    @Post(ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.CHANGE_FROM_NATIVE)
    suspend fun handleChangeFromNative(
        @Body request: MarkdownNativeEditorChangeApiRequest,
    ): NativeEditorChangeApiResponse =
        withRequestContext(out) {
            val result = thorgKernel.api.vsc.activeMarkdownEditor.handleChangeFromNative(request)
            result.toNativeEditorApiResponse()
        }

    /**
     * Handle markdown changes from the WYSIWYG webview editor.
     *
     * Accepts pre-split content (markdown body + frontmatter JSON).
     * Writes to disk and broadcasts to native editor via SSE.
     *
     * Response will never include frontmatter-related error statuses since
     * webview sends pre-parsed content (frontmatter has already been validated).
     */
    @Post(ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.CHANGE_FROM_WEBVIEW)
    suspend fun handleChangeFromWebview(
        @Body request: MarkdownThorgWYSIWYGEditorChangeApiRequest,
    ): WebviewEditorChangeApiResponse =
        withRequestContext(out) {
            val result = thorgKernel.api.vsc.activeMarkdownEditor.handleChangeFromWebview(request)
            result.toWebviewEditorApiResponse()
        }
}
