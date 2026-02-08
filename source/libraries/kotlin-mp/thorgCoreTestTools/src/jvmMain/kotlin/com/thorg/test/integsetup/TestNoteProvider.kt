package com.thorg.test.integsetup

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.exception.surface.AsgardFileAlreadyExistsException
import com.asgard.core.file.Directory
import com.thorg.test.integsetup.impl.TestNoteProviderImpl
import com.thorg.testsetup.data.PreCopied
import com.thorg.testsetup.data.PreCopiedNotesReadyForMove

/**
 * Responsibility of providing files for load and integration tests.
 *
 * Use [[TestNoteProvider.instance]] to get implementation of this interface.
 *
 * - Note: [TestNoteProvider](thorg://notes/ncd8oogsocm9amwbbiktdgc)
 * - This class uses submodule: [markdown-files-for-tests](thorg://notes/liu1rb9wvfpinyq9j285713) for source note files.
 * */
@AnchorPoint("anchor_point.gqP1iY5XXtz3tegMwGJ6WOP0")
interface TestNoteProvider {
  /**
   * This command is designed to copy desired number of files into the
   * destination directory.
   *
   * This command will copy the files by using MOVE command, meaning it will pre-copy
   * the files into a temporary directory and then will move the files in when
   * [[PreCopiedNotesReadyForMove.moveToDestinationDirectory]] is invoked.
   *
   * ### Explanations:
   * #### Move usage
   * Is to induce issues that could arise with faster changes of file
   * system (as move will typically will be a faster command than copy requiring
   * only metadata changes on machines, if the file already lives on the same
   * disk volume).
   *
   * #### [[PreCopiedNotesReadyForMove]]
   * This is to allow the pre-copying to stage directory to happen outside our SLA
   * measurements. For us to be able to first pre-copy files, then start measuring indexing SLA
   * and move them in. Rather than accounting for buffer of preparing the files in staging
   * directory in our SLA measurements.
   *
   * This also allows us to set up waiting mechanism (knowing which note names we will expect)
   * on the kernel prior to making modifications on the kernel.
   *
   * ### Note sort/Note Choice
   * Notes are sorted by lexicographical order. This means that the notes
   * from `submodules/markdown-files-for-tests`/[markdown-files-for-tests](thorg://notes/liu1rb9wvfpinyq9j285713)
   * that start with letters like `a.` have priority of being picked up by tests.
   *
   * Use case: put more interesting (eg. edge cases) notes in [submodules/markdown-files-for-tests]
   * to start with hierarchy of `a.`
   *
   * @throws AsgardFileAlreadyExistsException when destination directory already has
   *         a file that matches the name of file that we aimed to copy */
  fun preCopyToStaging(
    indexRange: IntRange,
    finalDestinationDir: Directory,
  ): PreCopied

  fun preCopyToStagingAll(finalDestinationDir: Directory): PreCopied

  fun preCopyToStagingThatStartWith(
    startWith: FilterNotesStartWith,
    finalDestinationDir: Directory,
  ): PreCopied

  fun preCopyToStaging(
    howManyNotes: Int,
    finalDestinationDir: Directory,
  ): PreCopied = preCopyToStaging(0 until howManyNotes, finalDestinationDir)

  fun verifyAbleToParseAllNotes()

  companion object {
    fun instance(): TestNoteProvider = TestNoteProviderImpl.instance()
  }
}
