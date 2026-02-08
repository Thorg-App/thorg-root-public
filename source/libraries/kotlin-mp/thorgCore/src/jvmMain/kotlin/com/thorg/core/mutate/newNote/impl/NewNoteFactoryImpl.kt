package com.thorg.core.mutate.newNote.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.file.File
import com.asgard.core.file.file
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.yaml.InternalYamlElement
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.core.util.time.currentMillis
import com.thorg.core.data.BasicNoteMetadata
import com.thorg.core.data.BasicNoteMetadataFormatter
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.impl.NoteImpl
import com.thorg.core.exception.NoteCreationFailedException
import com.thorg.core.markdown.shallowParse.data.ShallowParsedData
import com.thorg.core.markdown.shallowParse.impl.FrontMatterProcessor
import com.thorg.core.mutate.NoteFileWriter
import com.thorg.core.mutate.newNote.NewNoteFactory
import com.thorg.core.util.NoteIdGenerator
import com.thorg.core.visitHistory.RecentlyCreatedNoteTracker

class NewNoteFactoryImpl(
  private val outFactory: OutFactory,
  private val noteIdGenerator: NoteIdGenerator,
  private val basicNoteMetadataFormatter: BasicNoteMetadataFormatter,
  private val markdownFrontmatterRejoiner: FrontMatterProcessor,
  private val noteWriter: NoteFileWriter,
  private val yamlMapper: YamlMapper = yamlMapper(),
  private val noteSupportProviders: NoteSupportProviders,
  private val recentlyCreatedNoteTracker: RecentlyCreatedNoteTracker,
) : NewNoteFactory {
  val out = outFactory.getOutForClass(NewNoteFactoryImpl::class)

  /**
   * Creates a new Note and writes to a file as a single operation. This is intended to protect the note index from
   * the case where writing to a file fails. If I try to create a new note, and the file write fails, then this will
   * throw an exception rather than returning a new Note. We only want Notes that represent real files.
   */
  override suspend fun createNewNote(
    noteName: String,
    rawNoteContent: String,
    optionalFrontMatter: FrontMatter,
    vault: Vault,
  ): Note {
    out.debug("creating_new_note") {
      listOf(
        Val(noteName, ValType.NOTE_NAME),
        Val(vault.name, ValType.VAULT_NAME),
      )
    }

    val newNote =
      createNewNoteWithoutSavingToFile(
        noteName,
        rawNoteContent,
        optionalFrontMatter,
        vault,
      )
    writeNoteToFileOrThrow(newNote)

    // Track as recently created for visit history "close vicinity to create" optimization
    recentlyCreatedNoteTracker.recordNoteCreated(newNote.id)

    return newNote
  }

  override fun createNewNoteWithoutSavingToFile(
    noteName: String,
    rawNoteContent: String,
    optionalFrontMatter: FrontMatter,
    vault: Vault,
  ): Note {
    val formattedFileMetadata = basicNoteMetadataFormatter.formatFileInfoFromNoteName(noteName, vault)

    val newFrontMatter = generateFrontMatter(formattedFileMetadata, optionalFrontMatter)

    return createNewNoteFromFormattedDataWithoutFileWrite(
      formattedFileMetadata,
      newFrontMatter,
      rawNoteContent,
      vault,
    )
  }

  private fun generateFrontMatter(
    fileMetadata: BasicNoteMetadata,
    optionalFrontMatter: FrontMatter,
  ): FrontMatter {
    val noteId = noteIdGenerator.generateUniqueNoteId()

    return generateFrontMatterFromFormattedMetadata(
      fileMetadata,
      noteId,
      optionalFrontMatter = optionalFrontMatter,
    )
  }

  private fun createNewNoteFromFormattedDataWithoutFileWrite(
    fileMetadata: BasicNoteMetadata,
    frontMatter: FrontMatter,
    rawNoteContent: String,
    vault: Vault,
  ): Note {
    val shallowParsedData =
      ShallowParsedData(
        fileNameWithoutExtension = fileMetadata.fileNameWithoutExtension,
        fileNameWithoutExtensionLowercase = fileMetadata.fileNameWithoutExtensionLowercase,
        fileNameWithExtension = fileMetadata.fileNameWithExtension,
        fullFilePath = fileMetadata.fullFilePath,
        parentNoteNameLowercase = fileMetadata.parentNoteNameLowercase,
        fmTitle = fileMetadata.title,
        markdownContentRaw = rawNoteContent,
        fmId = (frontMatter.get("id") as InternalYamlLiteral).value,
        fmDesc = (frontMatter.get("desc") as? InternalYamlLiteral)?.value ?: "",
        // We don't yet have OS updated millis but current millis seem like
        // a reasonable value to put here. An alternative could be to make this
        // null UNTIL we have actual OS modified millis of a file.
        // TODO: consider making this NULL instead of putting current millis.
        //       for it to more properly reflect milliseconds of file modified.
        osUpdatedMillis = currentMillis(),
        frontMatterMap = frontMatter.data,
        frontMatterRaw = yamlMapper.toYamlString(frontMatter.data),
        noteEntireTextRaw =
          markdownFrontmatterRejoiner.rejoin(
            frontMatter.data,
            rawNoteContent,
          ),
      )
    return NoteImpl.create(shallowParsedData, vault, noteSupportProviders)
  }

  fun verifyFileDoesNotExistOrThrow(
    file: File,
    noteName: String,
  ) {
    if (file.exists()) {
      throw NoteCreationFailedException(
        MessageWithValues(
          "File already exists",
          Val(file.path.toString(), ValType.FILE_PATH_STRING),
          Val(file.path.toString(), ValType.FILE_PATH_STRING),
          Val(noteName, ValType.NOTE_NAME),
        ),
      )
    }
  }

  private fun generateFrontMatterFromFormattedMetadata(
    basicNoteMetadata: BasicNoteMetadata,
    noteId: String,
    optionalFrontMatter: FrontMatter,
  ): FrontMatter {
    val frontMatterMap: MutableMap<InternalYamlElement, InternalYamlElement> =
      mutableMapOf(
        InternalYamlLiteral("id") to InternalYamlLiteral(noteId),
        InternalYamlLiteral("title") to InternalYamlLiteral(basicNoteMetadata.title),
      )
    frontMatterMap.putAll(optionalFrontMatter.data.value)
    return FrontMatter(InternalYamlMap(frontMatterMap))
  }

  private suspend fun writeNoteToFileOrThrow(newNote: Note) {
    try {
      out.debug(
        "writing_new_note_to_file",
      ) {
        listOf(
          Val(newNote.fullFilePathStr!!, ValType.FILE_PATH_STRING),
        )
      }

      verifyFileDoesNotExistOrThrow(file(newNote.fullFilePathStr!!), newNote.noteNameOriginalCase)

      noteWriter.writeToFile(newNote)
    } catch (fileException: AsgardFileException) {
      throw noteCreationFailedException(newNote, fileException)
    }
  }

  private fun noteCreationFailedException(
    newNote: Note,
    fileException: AsgardFileException,
  ) = NoteCreationFailedException(
    MessageWithValues(
      "Failed to write note to file: ${newNote.noteNameOriginalCase}",
      Val(
        yamlMapper.toYamlString(newNote.frontMatter.data),
        ValType.NOTE_FRONT_MATTER_RAW,
      ),
      Val(newNote.markdownContentRaw(), ValType.NOTE_CONTENT_RAW),
      Val(filePath(newNote.fullFilePathStr!!), ValType.FILE_PATH_STRING),
    ),
    fileException,
  )
}
