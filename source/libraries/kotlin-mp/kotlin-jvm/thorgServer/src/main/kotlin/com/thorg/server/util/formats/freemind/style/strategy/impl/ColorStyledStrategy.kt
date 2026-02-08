package com.thorg.server.util.formats.freemind.style.strategy.impl

import com.thorg.core.data.NoteCompositeByNameFiltered
import com.thorg.server.util.formats.freemind.format.data.EdgeStyle
import com.thorg.server.util.formats.freemind.style.data.NodeStyle
import com.thorg.server.util.formats.freemind.style.strategy.ColorStylingStrategy
import com.thorg.server.util.formats.freemind.style.strategy.StylingStrategy

class ColorStyledStrategy(
  private val defaultValuesStrategy: StylingStrategy,
  private val colorStylingStrategy: ColorStylingStrategy,
) : StylingStrategy {
  override fun determineStyle(noteComposite: NoteCompositeByNameFiltered): NodeStyle {
    val defaultStyle = defaultValuesStrategy.determineStyle(noteComposite)

    return NodeStyle(
      backgroundColor = defaultStyle.backgroundColor,
      textColor = defaultStyle.textColor,
      edgeStyle =
        EdgeStyle(
          color = colorStylingStrategy.getColor(noteComposite),
          width = defaultStyle.edgeStyle.width,
        ),
      fontStyle = defaultStyle.fontStyle.copy(),
    )
  }
}
