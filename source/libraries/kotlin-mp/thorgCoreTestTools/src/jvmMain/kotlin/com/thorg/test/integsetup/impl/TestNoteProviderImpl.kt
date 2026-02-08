package com.thorg.test.integsetup.impl

import com.asgard.core.file.*
import com.asgard.core.file.impl.filePath
import com.asgard.core.util.env
import com.asgard.testTools.TestPathMakerV2
import com.thorg.core.markdown.shallowParse.NoteShallowParserL1
import com.thorg.test.integsetup.FilterNotesStartWith
import com.thorg.test.integsetup.TestNoteProvider
import com.thorg.testsetup.CommonTF
import com.thorg.testsetup.data.PreCopied
import com.thorg.testsetup.data.PreCopiedNotesReadyForMove
import com.thorg.testsetup.data.PristineSourceDataNote

private val instance = TestNoteProviderImpl(CommonTF.shallowNoteParser)

/** Notes within the GIT directory that we should not be chaning.
 *
 *  Only copies of these notes can be changed. */
data class PristineSourceDataNotes(
  val finalDestinationDir: Directory,
  val notes: List<PristineSourceDataNote>,
) {
  fun copyToStaging(shouldAppendReversedIdToContent: Boolean): PreCopiedNotesReadyForMove {
    // Now let's copy these files into a staging directory
    val brandNewStagingDir = TestPathMakerV2.instance().getBrandNewFolderInTmpDir(mkdirs = true)

    // Copy the files that we want into staging directory. The copied files will
    // be allowed to be moved without disturbing the original source files.
    this
      .notes
      .forEach {
        it.copyToStaging(brandNewStagingDir, shouldAppendReversedIdToContent)
      }

    val filesToMove = brandNewStagingDir.listFiles()

    // Make sure the destination directory does not contain any of files with name
    // clash from the requested files
    finalDestinationDir.verifyDoesNotContainFileNamesAs(filesToMove)

    // Here we will parse the source files prior to moving them, to allow us to
    // perform any indexing assertions faster after the move (without having to
    // parse the files).
    val parsedList =
      filesToMove
        .map { CommonTF.shallowNoteParser.shallowParse(it) }
        .map {
          com.thorg.testsetup.data.TestNoteContentData
            .create(it)
        }

    return PreCopiedNotesReadyForMove(
      finalDestinationDir,
      brandNewStagingDir,
      filesToMove,
      parsedList,
    )
  }
}

/**
 * Implementation of [[TestNoteProvider]].
 *
 * Use [[TestNoteProviderImpl.instance]] to get an instance of this class.
 *
 * This class will use the following repository:
 * [markdown-files-for-tests](thorg://notes/liu1rb9wvfpinyq9j285713) for
 * getting the files.
 * */
class TestNoteProviderImpl(
  private val noteShallowParserL1: NoteShallowParserL1,
) : TestNoteProvider {
  /**
   * Source markdown files; NOT meant to be modified by tests. These files are meant to be
   * copied, and copies of these files are free to be modified by tests.
   * */
  private val sourceMarkdownFiles: List<File> = getSourceMarkdownFiles()

  companion object {
    fun instance(): TestNoteProvider = instance

    /** Get [sourceMarkdownFiles] */
    private fun getSourceMarkdownFiles(): List<File> {
      val submoduleDir =
        filePath(env("THORG_ROOT"))
          .resolveStrictlyPrefixed("submodules")
          .resolveStrictlyPrefixed("markdown-files-for-tests")
          .toDirectory()

      submoduleDir.exists() ||
        throw IllegalStateException(
          "Submodule not found: $submoduleDir did you run initialization scripts from [thorgRoot Setup](thorg://notes/5own2wngo0hjtrw6f8yq7wd)? ",
        )

      val notesDir = submoduleDir.resolveDirectory("notes")

      notesDir.exists() ||
        throw IllegalStateException(
          "Notes directory not found: [$notesDir] make sure that submodules are setup by following scripts from [thorgRoot Setup](thorg://notes/5own2wngo0hjtrw6f8yq7wd)",
        )

      val markdownFiles =
        notesDir
          .listFiles()
          .filter {
            it.extension == "md"
          }.filter {
            // root.md is a special file for Dendron vaults.
            it.name != "root.md"
          }.sortedBy {
            // We will sort the notes by name so that we have deterministic order of what test notes
            // are prioritized to be retrieved for testing. By sorting by name we get lexicographical ordering
            // so that notes that start with letters like 'a.' will get priority of being picked up by
            // tests, and we can add more interesting cases under such hierarchies.
            it.name
          }

      val minExpectedNumberOfFiles = 10000
      markdownFiles.size > minExpectedNumberOfFiles ||
        throw IllegalStateException(
          "Expected at least $minExpectedNumberOfFiles markdown files in $notesDir, but found only ${markdownFiles.size}",
        )

      return markdownFiles
    }
  }

  override fun preCopyToStaging(
    indexRange: IntRange,
    finalDestinationDir: Directory,
  ): PreCopied = createPreCopied(getSourceNotes(finalDestinationDir, indexRange))

  private fun createPreCopied(sourceNotes: PristineSourceDataNotes) =
    PreCopied(
      stagedAsIs = sourceNotes.copyToStaging(shouldAppendReversedIdToContent = false),
      appendedReverseId = sourceNotes.copyToStaging(shouldAppendReversedIdToContent = true),
    )

  override fun preCopyToStagingAll(finalDestinationDir: Directory): PreCopied =
    preCopyToStaging(
      IntRange(0, sourceMarkdownFiles.size - 1),
      finalDestinationDir,
    )

  override fun preCopyToStagingThatStartWith(
    startWith: FilterNotesStartWith,
    finalDestinationDir: Directory,
  ): PreCopied = createPreCopied(getSourceNotesThatStartWith(finalDestinationDir, startWith))

  private fun getSourceNotesThatStartWith(
    finalDestinationDir: Directory,
    startWith: FilterNotesStartWith,
  ) = PristineSourceDataNotes(
    finalDestinationDir,
    sourceMarkdownFiles
      .filter { it.name.startsWith(startWith.value) }
      .map { PristineSourceDataNote(it) },
  )

  private fun getSourceNotes(
    finalDestinationDir: Directory,
    indexRange: IntRange,
  ): PristineSourceDataNotes {
    indexRange.first >= 0 || throw IllegalArgumentException("Index range start must be greater than or equal to 0")

    indexRange.last < sourceMarkdownFiles.size ||
      throw IllegalArgumentException(
        "Index range end must be less than markdownFiles.size=[${sourceMarkdownFiles.size}] was indexRange=[${indexRange.last}]",
      )

    return PristineSourceDataNotes(
      finalDestinationDir,
      sourceMarkdownFiles
        .subList(indexRange.first, indexRange.last + 1)
        .map { PristineSourceDataNote(it) },
    )
  }

  override fun verifyAbleToParseAllNotes() {
    sourceMarkdownFiles
      .map {
        noteShallowParserL1.shallowParse(it)
      }.map {
        com.thorg.testsetup.data.TestNoteContentData
          .create(it)
      }
  }
}
