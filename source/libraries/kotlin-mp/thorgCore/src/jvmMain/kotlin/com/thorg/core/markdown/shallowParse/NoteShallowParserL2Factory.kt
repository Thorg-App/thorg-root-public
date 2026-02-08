package com.thorg.core.markdown.shallowParse

import com.asgard.core.out.OutFactory

import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.markdown.shallowParse.impl.NoteShallowParserL2Impl

interface NoteShallowParserL2Factory {
  fun getNoteShallowParserL2(
    outFactory: OutFactory,
    noteSupportProviders: NoteSupportProviders,
    noteShallowParserL1: NoteShallowParserL1,
  ): NoteShallowParserL2
}

class RealNoteShallowParserL2Factory : NoteShallowParserL2Factory {
  override fun getNoteShallowParserL2(
    outFactory: OutFactory,
    noteSupportProviders: NoteSupportProviders,
    noteShallowParserL1: NoteShallowParserL1,
  ): NoteShallowParserL2 =
    NoteShallowParserL2Impl(
      outFactory = outFactory,
      noteSupportProviders = noteSupportProviders,
      noteShallowParserL1 = noteShallowParserL1,
    )
}

/** Gives [noteShallowParserL2] value */
class FakeNoteShallowParserL2Factory(
  private val noteShallowParserL2: NoteShallowParserL2,
) : NoteShallowParserL2Factory {
  override fun getNoteShallowParserL2(
    outFactory: OutFactory,
    noteSupportProviders: NoteSupportProviders,
    noteShallowParserL1: NoteShallowParserL1,
  ): NoteShallowParserL2 = noteShallowParserL2
}
