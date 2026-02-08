package com.thorg.core.kernel.config

import com.asgard.core.annotation.AnchorPoint

/**
 * Configuration for markdown editor behavior.
 */
@AnchorPoint("anchor_point.RDxZxzHc8MYUTWQHU7cST2yN.E")
data class MarkdownEditorConfig(
    /**
     * Whether to emit MarkdownContentChangedEvent when webview editor changes content.
     *
     * When false (default), changes from WebviewEditor do NOT trigger event emission -
     * VSCode's file-watching handles native editor refresh automatically.
     *
     * When true, events are emitted for all origins (used in tests that verify SSE path).
     */
    val emitEventsFromWebviewToNative: Boolean = false,
)
