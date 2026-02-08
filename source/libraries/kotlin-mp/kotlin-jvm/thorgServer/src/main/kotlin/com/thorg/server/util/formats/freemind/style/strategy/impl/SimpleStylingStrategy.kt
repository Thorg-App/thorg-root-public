package com.thorg.server.util.formats.freemind.style.strategy.impl

import com.thorg.core.data.NoteCompositeByNameFiltered
import com.thorg.server.util.formats.freemind.format.data.EdgeStyle
import com.thorg.server.util.formats.freemind.style.data.FontStyle
import com.thorg.server.util.formats.freemind.style.data.NodeStyle
import com.thorg.server.util.formats.freemind.style.strategy.StylingStrategy

private const val GRAY_BLUEISH_FROM_MINDNODE_CANVAS = "#455A64"

// Example implementation of a StylingStrategy
class SimpleStylingStrategy : StylingStrategy {
  override fun determineStyle(noteComposite: NoteCompositeByNameFiltered): NodeStyle {
    // Define logic to determine style based on noteComposite properties
    return NodeStyle(
      backgroundColor = GRAY_BLUEISH_FROM_MINDNODE_CANVAS,
      textColor = "#F3F3F3",
      edgeStyle = EdgeStyle(color = "#FFCD3B", width = 6),
      fontStyle = FontStyle(name = "HelveticaNeue", size = 20),
    )
  }
}
