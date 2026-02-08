package com.thorg.server.util.formats.freemind.style.strategy

import com.thorg.core.data.NoteCompositeByNameFiltered
import com.thorg.server.util.formats.freemind.style.data.NodeStyle

/**
 * Interface for styling strategy.
 * Implement this to define different styling for nodes.
 */
interface StylingStrategy {
  fun determineStyle(noteComposite: NoteCompositeByNameFiltered): NodeStyle
}
