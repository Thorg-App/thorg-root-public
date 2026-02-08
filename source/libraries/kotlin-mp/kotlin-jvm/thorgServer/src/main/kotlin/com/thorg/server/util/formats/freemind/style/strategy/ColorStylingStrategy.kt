package com.thorg.server.util.formats.freemind.style.strategy

import com.thorg.core.data.NoteCompositeByNameFiltered

interface ColorStylingStrategy {
  fun getColor(noteComposite: NoteCompositeByNameFiltered): String
}
