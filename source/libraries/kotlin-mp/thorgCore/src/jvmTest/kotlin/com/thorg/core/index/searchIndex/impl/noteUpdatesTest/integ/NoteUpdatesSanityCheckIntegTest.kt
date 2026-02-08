package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.integ

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.File
import com.asgard.core.file.file
import com.asgard.core.platform.SimplifiedOS
import com.asgard.testTools.AsgardKoTestRunner
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.isIntegTestEnabled
import com.testsetup.testdata.getLookUpCasesAfterNewNoteCreation
import com.testsetup.testdata.getLookupCasesAfterDeletion
import com.testsetup.testdata.getLookupTestCases
import com.testsetup.testdata.getSearchCasesAfterDeletion
import com.testsetup.testdata.getSearchCasesAfterNewNoteCreation
import com.testsetup.testdata.getSearchCasesAfterNoteUpdate
import com.testsetup.testdata.getSearchTestCases
// import com.testsetup.testdata.getSearchTestCasesAcrossVaultNoteMetadataDependent  // SKIPPED: see comment at line ~82
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.index.searchIndex.impl.testutil.IndexUpdatedWaiter
import com.thorg.core.markdown.shallowParse.NoteShallowParserL1
import com.thorg.core.markdown.shallowParse.impl.NoteShallowParserL2Impl
import com.thorg.core.markdown.shallowParse.standard
import com.thorg.core.testing.TestDataCommit
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.await.file_change_processed.FileChangeProcessedForFileByContentAwaiter
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.CommonTF
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import kotlin.time.Duration.Companion.milliseconds

fun main(args: Array<String>) {
  AsgardKoTestRunner.run(NoteUpdatesSanityCheckIntegTest::class)
}

/**
 * [NoteUpdatesSanityCheckIntegTest](thorg://notes/rk66s0izn4uo6wpdmc21ruv)
 *
 * This class is all organized into a single test case because expected behavior is stateful, i.e. checking the size
 * of the notes list in the vault depends on all previous operations on the index, not just the operation under test.
 *
 * This is not ideal for debugging, but is more efficient than running the entire test suite setup for each operation.
 * In theory, we should be able to force test execution to be sequential by setting
 * ```kt
 * override fun testCaseOrder() = TestCaseOrder.Sequential
 * ```
 * in the DescribeSpec class, but experimentally, this still does work when splitting up this suite across different
 * `describe` blocks.
 */
@OptIn(ExperimentalKotest::class)
@AnchorPoint("anchor_point.XJgPdNSp6xcXJ1keX81e1M0c")
class NoteUpdatesSanityCheckIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Note updates integ testing with file system interactions")
        .config(enabledIf = { isIntegTestEnabled() }) {

          val thorgKernel = kernel

          val indexUpdatedWaiter = IndexUpdatedWaiter.create(thorgKernel, outFactory)
          val originalWorkspaceSize = thorgKernel.workspace().notes().size
          val deletedNotes: MutableList<Note> = mutableListOf()
          val vaultUnderTest = thorgKernel.workspace().getVaults().first()
          val vaultPath: String = vaultUnderTest.directory.path.absoluteNormalizedPathStr

          val sep = SimplifiedOS.CURRENT.fileSeparator

          fun formatFilePathInVaultForNoteName(noteName: String): File = file("$vaultPath$sep$noteName.md")

          // GIVEN A WORKSPACE WITH VAULT AT A KNOWN COMMIT, INDEX FINDS EXPECTED FILES
          runTestsForSearchTestCases(getSearchTestCases(), thorgKernel)
          // SKIPPED: getSearchTestCasesAcrossVaultNoteMetadataDependent test case
          // This test expects notes sorted by update date. Since we now derive update time from
          // OS filesystem modification time (osUpdatedMillis) instead of frontmatter 'updated' field,
          // test files checked out from git have identical timestamps, causing indeterminate sort order.
          // To re-enable: either use git-restore-mtime before indexing, or touch test files with
          // different timestamps during test setup.
          // runTestsForSearchTestCases(getSearchTestCasesAcrossVaultNoteMetadataDependent(thorgKernel), thorgKernel)
          runTestForLookupCases(getLookupTestCases(), thorgKernel)

          // FILE DELETION TEST
          val noteParser =
            NoteShallowParserL2Impl(
              outFactory,
              NoteSupportProviders(
                kernel.workspace().noteNameIndex(),
                kernel.workspace().supporters.contextResolver,
                kernel.workspace().supporters.linkIndex,
                kernel.visitHistoryService,
              ),
              NoteShallowParserL1.standard(CommonTF.yamlMapper),
            )

          // parse notes for files which we plan to delete so that we can easily add them back in later
          deletedNotes.addAll(
            noteParser.shallowParse(
              vaultUnderTest,
              listOf(
                file("$vaultPath${sep}test-data.birds.Hoatzin.md"),
                file("$vaultPath${sep}test-data.birds.Dickcissel.md"),
                file("$vaultPath${sep}test-data.birds.Perplexing-scrubwren.md"),
              ),
            ),
          )

          // actually delete the files
          val numDeletedFiles =
            deleteNotesByName(
              vaultPath,
              listOf(
                "test-data.birds.Hoatzin",
                "test-data.birds.Dickcissel",
                "test-data.birds.Perplexing-scrubwren",
              ),
            )

          indexUpdatedWaiter.waitUntilFileChangesProcessed(3, originalWorkspaceSize - numDeletedFiles)

          // GIVEN FILES DELETED, INDEX AND VAULT SHOULD NOT CONTAIN DELETED FILES
          thorgKernel.workspace().notes().shouldHaveSize(originalWorkspaceSize - numDeletedFiles)
          runTestsForSearchTestCases(getSearchCasesAfterDeletion(), thorgKernel)
          runTestForLookupCases(getLookupCasesAfterDeletion(), thorgKernel)

          // add the same notes which were deleted back to the vault
          thorgKernel.addNewNotesFromOldNotes(vaultUnderTest, deletedNotes)

          indexUpdatedWaiter.waitUntilFileChangesProcessed(3, originalWorkspaceSize)

          // GIVEN SAME FILES ADDED BACK, INDEX AND VAULT SHOULD LOOK IDENTICAL TO ORIGINAL
          // STATE FROM PERSPECTIVE OF DATA CONTENT. METADATA such as 'updated' date is EXPECTED
          // TO BE DIFFERENT AFTER RECREATION.
          file("$vaultPath${sep}test-data.birds.Hoatzin.md").verifyExists()
          file("$vaultPath${sep}test-data.birds.Dickcissel.md").verifyExists()
          file("$vaultPath${sep}test-data.birds.Perplexing-scrubwren.md").verifyExists()
          thorgKernel.workspace().notes().shouldHaveSize(originalWorkspaceSize)
          runTestsForSearchTestCases(getSearchTestCases(), thorgKernel)
          runTestForLookupCases(getLookupTestCases(), thorgKernel)

          // note with name/content overlapping some other note in the repo
          val conflictingNoteName = "test-data.birds.Hoatzin-new-test-note"

          // TODO: WHEN we change this to top level note we are getting some ERRORs
          // Example:
          // val nonConflictingNoteName = "someNewNoteName1234"
          //
          // TODO: is to modify this test to use a top level as well as a nested note name.
          // And fix the errors.
          val nonConflictingNoteName = "someNewNoteName.ThatIsNotStoredInSubmoduleTestDataRepo"

          thorgKernel.addNewNotes(
            vaultUnderTest,
            listOf(
              conflictingNoteName,
              nonConflictingNoteName,
            ),
          )

          indexUpdatedWaiter.waitUntilFileChangesProcessed(2, originalWorkspaceSize + 2)

          testGetChildrenAfterCreate(
            ParentChildTestRequest(
              nonConflictingNoteName.split(".")[0],
              listOf(nonConflictingNoteName),
            ),
            thorgKernel,
          )

          // GIVEN NEW NOTES ADDED, INDEX AND VAULT DETECT NEW NOTES.
          // NOTE WITH CONTENT OVERLAP SHOULD NOW SHOW UP IN PREVIOUS SEARCH
          // NOTE WITH NO CONTENT OVERLAP SHOULD SHOW UP ONLY IN SPECIFIC SEARCH FOR IT
          formatFilePathInVaultForNoteName(conflictingNoteName).verifyExists()
          val nonConflictingNote = formatFilePathInVaultForNoteName(nonConflictingNoteName)
          nonConflictingNote.verifyExists()

          runTestsForSearchTestCases(getSearchCasesAfterNewNoteCreation(), thorgKernel)
          runTestForLookupCases(getLookUpCasesAfterNewNoteCreation(), thorgKernel)

          /** [[com.thorg.core.testing.TestCase.UPDATE_CONTENT_HOTTENTOT_BUTTONQUAIL]]
           *
           *  Perform UPDATE (not create or delete, but update of existing note).
           *  */
          val contentBeingUpdated = "Hottentot Buttonquail"

          /** A */
          val hottentotWaiter =
            FileChangeProcessedForFileByContentAwaiter(
              nonConflictingNote.path,
              contentBeingUpdated,
            )
          thorgKernel.registerEventListener(hottentotWaiter)

          nonConflictingNote.appendText(contentBeingUpdated, asNewLine = true)

          hottentotWaiter.waitForEventToHaveHadExpectedMarkdownContent()

          runTestsForSearchTestCases(getSearchCasesAfterNoteUpdate(), thorgKernel)

          testNoteContentInNoteNameIndex(
            NoteContentFromIndexAfterUpdate(
              nonConflictingNoteName,
              contentBeingUpdated,
            ),
            thorgKernel,
          )
        }
    },
    config = testConfig(),
  )

private fun testConfig(): ThorgKernelDescribeSpecConfig {
  val thorgTestContext = ThorgTestContext.empty()
  return ThorgKernelDescribeSpecConfig(
    thorgTestContext = thorgTestContext,
    kernelFactoryMethod = {
      ThorgKernelTestSetup.startKernelWaitFor(
        TestDataCommit.THORG_VAULT_PRIVATE_WITHOUT_ASSETS_MODIFIED_FOR_TESTS_1,
        listOf(WorkspaceStateMarker.SearchIsReady, WorkspaceStateMarker.LookupIsReady),
        NoteUpdatesSanityCheckIntegTest::class.simpleName!!,
        thorgTestContext = it,
      )
    },
    asgardDescribeSpecConfig =
      AsgardDescribeSpecConfig(
        testOutManager = thorgTestContext.testOutManager,
        // Experimenting with this out as this test is used as part of [thorg_dev.run_sanity_check],
        // seeing if stopping quickly would help speed up iterations.
        shouldStopOnFirstFailure = true,
        // Verify no output lines at or above data error level after each test.
        afterTestLogLevelVerifyConfig = VerifyNoLinesAtOrAbove.DATA_ERROR,
      ),
    delayAfterThorgKernelClose = 50.milliseconds,
  )
}
