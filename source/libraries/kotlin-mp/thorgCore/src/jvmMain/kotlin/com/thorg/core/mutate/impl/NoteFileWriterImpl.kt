package com.thorg.core.mutate.impl

import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.file.file
import com.asgard.core.serialization.yaml.yamlMapper
import com.thorg.core.data.core.Note
import com.thorg.core.markdown.shallowParse.impl.FrontMatterProcessor
import com.thorg.core.mutate.NoteFileWriter

class NoteFileWriterImpl(
  private val markdownFrontMatterRejoiner: FrontMatterProcessor =
    FrontMatterProcessor(yamlMapper()),
) : NoteFileWriter {
  override fun writeToFile(note: Note): File = writeToFileImpl(note)

  override fun updateNoteContentAndWriteToFile(
    note: Note,
    newMarkdownContent: String,
  ): File {
    note.setMarkdownContentRawInMemory(newMarkdownContent)

    return writeToFileImpl(note)
  }

  private fun writeToFileImpl(note: Note): File {
    return writeToFile(note, note.filePath)
  }

  override fun writeToFile(note: Note, destination: FilePath): File {
    val rawContent = note.markdownContentRaw()
    val frontMatterMap = note.frontMatter.data

    val fullNoteContent = markdownFrontMatterRejoiner.rejoin(frontMatterMap, rawContent)

    val destinationFile = destination.toFile()
    destinationFile.writeText(fullNoteContent)

    return destinationFile
  }
}
