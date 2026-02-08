package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.integ

import com.asgard.core.file.file
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.util.verify
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.Vault
import com.thorg.core.data.impl.BasicNoteMetadataFormatterImpl
import com.thorg.core.markdown.shallowParse.impl.FrontMatterProcessor
import com.thorg.core.mutate.impl.NoteFileWriterImpl
import com.thorg.core.mutate.newNote.impl.NewNoteFactoryImpl
import com.thorg.core.util.impl.NoteIDGeneratorImpl
import com.thorg.core.visitHistory.impl.RecentlyCreatedNoteTrackerImpl
import com.thorg.testsetup.CommonTF
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests

suspend fun ThorgKernelForTests.addNewNotesFromOldNotes(
  vault: Vault,
  notes: List<Note>,
) {
  val newNoteFactory = newNoteFactoryImpl()

  notes.map { note ->
    newNoteFactory.createNewNote(
      note.noteNameOriginalCase,
      note.markdownContentRaw(),
      FrontMatter(InternalYamlMap(emptyMap())),
      vault,
    )
  }
}

suspend fun ThorgKernelForTests.addNewNotes(
  vault: Vault,
  noteNames: List<String>,
): List<Note> {
  val newNoteFactory = newNoteFactoryImpl()
  val createdNotes =
    noteNames.map { noteName ->
      newNoteFactory.createNewNote(
        noteName,
        createTestNoteContentForNewNote(noteName),
        FrontMatter(InternalYamlMap(emptyMap())),
        vault,
      )
    }

  return createdNotes
}

private suspend fun ThorgKernelForTests.newNoteFactoryImpl(): NewNoteFactoryImpl {
  val noteNameIndex = this.workspace().noteNameIndex()

  val newNoteFactory =
    NewNoteFactoryImpl(
      outFactory = outFactory,
      noteIdGenerator = NoteIDGeneratorImpl(),
      basicNoteMetadataFormatter = BasicNoteMetadataFormatterImpl(),
      markdownFrontmatterRejoiner = FrontMatterProcessor(CommonTF.yamlMapper),
      noteWriter = NoteFileWriterImpl(),
      yamlMapper = CommonTF.yamlMapper,
      noteSupportProviders =
        NoteSupportProviders(
          noteNameIndex = noteNameIndex,
          contextResolver = this.workspace().supporters.contextResolver,
          linkIndex = this.workspace().supporters.linkIndex,
          visitHistoryService,
        ),
      recentlyCreatedNoteTracker = RecentlyCreatedNoteTrackerImpl.create(),
    )
  return newNoteFactory
}

fun createTestNoteContentForNewNote(noteName: String) = "$noteName note content"

fun deleteNotesByName(
  vaultPath: String,
  noteNames: List<String>,
): Int {
  noteNames.forEach {
    val fileToDelete = file("$vaultPath/$it.md")
    fileToDelete.delete()
    verify(
      !fileToDelete.exists(),
      "File should be deleted, but is not: $fileToDelete",
    )
  }
  return noteNames.size
}
