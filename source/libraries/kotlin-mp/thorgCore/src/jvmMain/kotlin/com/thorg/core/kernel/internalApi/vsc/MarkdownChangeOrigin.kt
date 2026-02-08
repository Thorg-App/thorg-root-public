package com.thorg.core.kernel.internalApi.vsc

/**
 * Enum indicating the source of a markdown content change.
 *
 * Used for routing SSE events to the correct destination and for defensive
 * logging to detect potential synchronization loops.
 */
enum class MarkdownChangeOrigin {
    /** Change originated from the native VSCode text editor */
    NativeEditor,

    /** Change originated from the WYSIWYG webview editor */
    WebviewEditor;

    /** Returns the opposite editor (for routing broadcasts). */
    fun opposite(): MarkdownChangeOrigin = when (this) {
        NativeEditor -> WebviewEditor
        WebviewEditor -> NativeEditor
    }
}
