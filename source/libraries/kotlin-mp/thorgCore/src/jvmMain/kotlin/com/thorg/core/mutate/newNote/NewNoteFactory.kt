package com.thorg.core.mutate.newNote

import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.yaml.YamlMapper
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.Vault
import com.thorg.core.data.impl.BasicNoteMetadataFormatterImpl
import com.thorg.core.markdown.shallowParse.impl.FrontMatterProcessor
import com.thorg.core.mutate.NoteFileWriter
import com.thorg.core.mutate.newNote.impl.NewNoteFactoryImpl
import com.thorg.core.util.impl.NoteIDGeneratorImpl
import com.thorg.core.visitHistory.RecentlyCreatedNoteTracker

/**
 * Using the term "NewNote" instead of simply "Note" to hint that this factory is not intended
 * for creating note objects from parsed files, but rather for creating new notes from user input which do
 * not yet have a file.
 *
 * For parsing existing files to Notes, see [[com.thorg.parse.NoteParser]].
 */
interface NewNoteFactory {
  suspend fun createNewNote(
    noteName: String,
    rawNoteContent: String,
    optionalFrontMatter: FrontMatter,
    vault: Vault,
  ): Note

  /** Exposed primarily for test usage. */
  fun createNewNoteWithoutSavingToFile(
    noteName: String,
    rawNoteContent: String,
    optionalFrontMatter: FrontMatter,
    vault: Vault,
  ): Note

  companion object {
    fun standard(
      outFactory: OutFactory,
      yamlMapper: YamlMapper,
      noteWriter: NoteFileWriter,
      noteSupportProviders: NoteSupportProviders,
      recentlyCreatedNoteTracker: RecentlyCreatedNoteTracker,
    ) = NewNoteFactoryImpl(
      outFactory = outFactory,
      noteIdGenerator = NoteIDGeneratorImpl(),
      basicNoteMetadataFormatter = BasicNoteMetadataFormatterImpl(),
      markdownFrontmatterRejoiner = FrontMatterProcessor(yamlMapper),
      noteWriter = noteWriter,
      yamlMapper = yamlMapper,
      noteSupportProviders = noteSupportProviders,
      recentlyCreatedNoteTracker = recentlyCreatedNoteTracker,
    )
  }
}
