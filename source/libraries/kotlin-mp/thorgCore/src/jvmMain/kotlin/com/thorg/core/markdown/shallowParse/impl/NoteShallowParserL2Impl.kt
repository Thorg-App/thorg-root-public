package com.thorg.core.markdown.shallowParse.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardFileDoesNotExistException
import com.asgard.core.file.File
import com.asgard.core.file.toVal
import com.asgard.core.out.LogLevel.INFO_CHATTER
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.core.threading.parallel.runInParallel
import com.thorg.core.Constants
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.impl.NoteImpl
import com.thorg.core.exception.InvalidFrontMatterValueException
import com.thorg.core.exception.MissingFrontMatterRequiredValueException
import com.thorg.core.exception.MissingFrontmatterException
import com.thorg.core.extensions.isMarkdownExtension
import com.thorg.core.markdown.shallowParse.*
import com.thorg.core.markdown.shallowParse.data.FileAndMetadata
import com.thorg.core.markdown.shallowParse.data.NoteAndMetadata
import com.thorg.core.markdown.shallowParse.data.ShallowParseStatus
import com.thorg.core.markdown.shallowParse.data.ShallowParsedResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers

const val FILE_WAS_YANKED_LOG_MESSAGE =
  "file_does_not_exist__can_happen_if_file_was_deleted_or_moved_right_after_modify_event_received"

/**
 * Implementation of [NoteShallowParserL2]
 * - Which is under [NoteShallowParserL3VaultAware]
 * - Which is on top of [NoteShallowParserL1]
 * */
class NoteShallowParserL2Impl(
  outFactory: OutFactory,
  private val noteSupportProviders: NoteSupportProviders,
  private val noteShallowParserL1: NoteShallowParserL1,
) : NoteShallowParserL2 {
  private val out: Out = outFactory.getOutForClass(NoteShallowParserL2Impl::class)

  fun quickParse(
    vault: Vault,
    file: File,
  ): Note {
    val shallowParsedData = noteShallowParserL1.shallowParse(file)

    return NoteImpl.create(shallowParsedData, vault, noteSupportProviders)
  }

  override suspend fun shallowParse(vault: Vault): List<Note> {
    return this.shallowParse(vault, vault.noteCandidateFiles())
  }

  override suspend fun shallowParse(
    vault: Vault,
    files: List<File>,
  ): List<Note> {
    val filesAndMetadata = files.map { FileAndMetadata(it, NoOpMetadata.Instance) }

    return shallowParseWithPassthrough(vault, filesAndMetadata)
      .filter { it.status.isShallowParseSuccess }
      .map { it.getNoteAndMetadata() }
      .map { it.note }
  }

  override suspend fun <T> shallowParseWithPassthrough(
    vault: Vault,
    filesAndMetadata: List<FileAndMetadata<T>>,
  ): List<ShallowParsedResult<T>> {
    val (markdownFiles, nonMarkdownFiles) =
      filesAndMetadata
        .partition { fam -> fam.file.isMarkdownExtension() }

    val tasks: List<suspend () -> ShallowParsedResult<T>?> =
      markdownFiles
        .map { fam ->
          suspend {
            try {
              val parsed = quickParse(vault, fam.file)

              ShallowParsedResult.parsed(
                fam.file,
                NoteAndMetadata(
                  parsed,
                  fam.metadata,
                ),
              )
            } catch (exc: Exception) {
              processParseException(fam, exc)
            }
          }
        }

    val shallowParsedResults: List<ShallowParsedResult<T>> =
      tasks
        .runInParallel(Constants.Timeout.ShallowParse.TIMEOUT_TOTAL, dispatcher = Dispatchers.Default)
        .filter { it.isSuccess }
        .mapNotNull { it.getOrThrow() }

    logSuccessShallowParse(vault, shallowParsedResults)

    val nonMarkdownResults =
      nonMarkdownFiles.map { fam -> ShallowParsedResult.nonMarkdown(fam.file, fam.metadata) }

    return shallowParsedResults + nonMarkdownResults
  }

  suspend fun <T> processParseException(
    fam: FileAndMetadata<T>,
    exc: Exception,
  ): ShallowParsedResult<T>? =
    when (exc) {
      is AsgardFileDoesNotExistException -> {
        out.infoHighlight(
          FILE_WAS_YANKED_LOG_MESSAGE,
          fam.file.toVal(),
        )

        ShallowParsedResult.missing(
          fam.file,
          fam.metadata,
        )
      }

      is MissingFrontmatterException -> {
        out.dataError(
          "file_without_frontmatter",
          Val(fam.file, ValType.FILE),
          Val(ThorgDocNoteId.NoteMustHaveFrontMatter, ValType.SERVER_DOC_NOTE_ID),
        )

        // [Edge-case: Frontmatter empty-at-parse for note that had frontmatter (during endurance testing)](thorg://notes/oitlf6u7kpvayqbtq5u4u0b)
        ShallowParsedResult.nonParseable(
          fam.file,
          fam.metadata,
          ShallowParseStatus.MissingFrontmatterSection,
        )
      }

      is InvalidFrontMatterValueException -> {
        // Use structured fields directly from exception - no fragile parsing needed
        val failReason = ShallowParseStatus.InvalidFrontmatterField(exc.fieldName, exc.details)

        out.dataError(
          "invalid_frontmatter_field",
          Val(fam.file, ValType.FILE),
          Val(failReason.toLogMessage(), ValType.STRING_USER_AGNOSTIC),
        )

        ShallowParsedResult.nonParseable(fam.file, fam.metadata, failReason)
      }

      is MissingFrontMatterRequiredValueException -> {
        // Use structured field directly from exception - no fragile parsing needed
        val failReason = ShallowParseStatus.MissingRequiredField(exc.fieldName)

        out.dataError(
          "missing_required_frontmatter_field",
          Val(fam.file, ValType.FILE),
          Val(failReason.toLogMessage(), ValType.STRING_USER_AGNOSTIC),
        )

        ShallowParsedResult.nonParseable(fam.file, fam.metadata, failReason)
      }

      is CancellationException -> {
        throw exc
      }

      else -> {
        // TODO: temporary way to not fail entire initialization if a single note
        // fails parsing. Temporary for 2 reasons:
        // 1. Wee need a more graceful way for handling parsing errors, to make
        // it more apparent to the user which notes could could be parsed.
        //
        // 2. We likely actually want to go forward with notes that do not
        // have a valid FrontMatter. If we fail to find the fields of
        // updated/created/title we can rely on the file name to be the title,
        // and use the file metadata for created and updated.
        //
        // Related to tracked bug:
        // [[tm.bug.unresolved.single-bad-note-causes-instantiation-failure]]
        // (thorg://notes/oloxov8vuejupqvo47dwozl/)
        out.dataError(
          "Failed to parse note - during quickParseWithPassthrough",
          Val(fam.file, ValType.FILE),
          Val(exc, ValType.THROWABLE_KT),
        )
        null
      }
    }

  private suspend fun <T> logSuccessShallowParse(
    vault: Vault,
    shallowParsedResults: List<ShallowParsedResult<T>>,
  ) {
    out.log(
      INFO_CHATTER,
      "shallow_parsed_notes_for_vault",
      mapOf(
        INFO_CHATTER to {
          listOf(
            Val(vault.name, ValType.VAULT_NAME),
            Val(
              shallowParsedResults
                .filter {
                  it.status.isShallowParseSuccess
                }.size,
              ValType.NUMBER_OF_NOTES,
              "number_of_notes_shallow_parsed_successfully",
            ),
            Val(
              shallowParsedResults
                .filter {
                  !it.status.isShallowParseSuccess
                }.size,
              ValType.NUMBER_OF_FILES,
              "number_of_files_not_shallow_parsed",
            ),
          )
        },
      ),
    )
  }
}

private class NoOpMetadata private constructor() {
  companion object {
    val Instance = NoOpMetadata()
  }
}
