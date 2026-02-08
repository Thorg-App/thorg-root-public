package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport

/**
 * Identifies an SSE stream endpoint.
 *
 * Used by listeners to identify themselves and for logging/debugging.
 */
@OmniExport
enum class SseStreamId {
    /** Main Thorg webview (note tree, metadata panel) */
    ThorgMainWebview,

    /** VSCode extension host */
    ThorgExtHost,
}
