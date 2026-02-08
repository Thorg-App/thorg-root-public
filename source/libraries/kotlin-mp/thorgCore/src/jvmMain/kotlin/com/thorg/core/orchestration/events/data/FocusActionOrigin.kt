package com.thorg.core.orchestration.events.data

import kotlinx.serialization.Serializable

/**
 * Identifies where a focus action originated from.
 *
 * Used by [FocusedNoteChangedEvent] to indicate the source of the focus change,
 * enabling downstream consumers (like SSE translators) to make routing decisions.
 */
@Serializable
enum class FocusActionOrigin {
  /** Focus change originated from the Thorg Main Webview. */
  ThorgMainWebview,

  /** Focus change originated from VSCode Host main editor. */
  VSCodeHostEditor,

}
