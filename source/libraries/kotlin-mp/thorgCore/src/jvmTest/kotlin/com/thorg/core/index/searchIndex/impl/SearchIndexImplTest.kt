package com.thorg.core.index.searchIndex.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.testsetup.testdata.SimpleSearchTestCase
import com.thorg.core.data.core.Note
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.index.NoteTestUtil
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.testing.TestDataCommit
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.extensions.shouldHaveNoteNames
import com.thorg.testsetup.extensions.shouldHaveSize
import io.kotest.common.ExperimentalKotest
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class UpdateSearchTestCase(
  val notesToUpdate: List<Note> = emptyList(),
  val noteIDsToDelete: List<String> = emptyList(),
  val simpleSearchTesCase: SimpleSearchTestCase,
)

private lateinit var thorgKernel: ThorgKernel

/**
 * Note: Most tests for this class are covered in [NoteUpdatesIntegTest](thorg://notes/rk66s0izn4uo6wpdmc21ruv)
 * This class now includes only basic tests for updating the search index.
 */
@OptIn(ExperimentalKotest::class)
class SearchIndexImplTest :
  AsgardDescribeSpec({

    afterSpec {
      if (::thorgKernel.isInitialized) {
        thorgKernel.close()
      }
    }

    describe("GIVEN workspace test data initialized to [SearchIsReady,LookupIsReady]")
      .config(enabledIf = { isIntegTestEnabled() }) {

        thorgKernel =
          ThorgKernelTestSetup.startKernelWaitFor(
            TestDataCommit.THORG_VAULT_PRIVATE_WITHOUT_ASSETS_MODIFIED_FOR_TESTS_1,
            listOf(
              WorkspaceStateMarker.SearchIsReady,
              WorkspaceStateMarker.LookupIsReady,
            ),
            "SearchIndexImplTest",
            thorgTestContext = ThorgTestContext.empty(),
          )
        val searchProcessor = thorgKernel.workspace().searchProcessor()

        describe("Update tests") {

          suspend fun getUpdateSearchIndexTestCases(): List<UpdateSearchTestCase> {
            val baseTestNoteName = "search-index.test.note-abc123"
            val baseTestNoteId = "12345678"

            val vaultUnderTest = thorgKernel.workspace().getVaults()[0]
            return listOf(
              UpdateSearchTestCase(
                notesToUpdate =
                  listOf(
                    NoteTestUtil.createSingleTestNote(
                      outFactory,
                      thorgKernel.workspace().directoryWorkspace.absoluteNormalizedPathStr,
                      vaultUnderTest.name,
                      noteName = baseTestNoteName,
                      noteId = baseTestNoteId,
                    ),
                  ),
                simpleSearchTesCase =
                  SimpleSearchTestCase(
                    description =
                      "Testing that we can add a test note to an existing index and search for it" +
                        "(note does not exist in a file), created directly as a Note object",
                    searchRequests =
                      listOf(
                        SimpleSearchRequestUI(baseTestNoteName),
                      ),
                    orderedNoteNames =
                      listOf(
                        baseTestNoteName,
                      ),
                    expectedNoteNameSize = 1,
                  ),
              ),
              UpdateSearchTestCase(
                notesToUpdate =
                  listOf(
                    NoteTestUtil.createSingleTestNote(
                      outFactory,
                      thorgKernel.workspace().directoryWorkspace.absoluteNormalizedPathStr,
                      vaultUnderTest.name,
                      noteName = "$baseTestNoteName.updated",
                      noteId = baseTestNoteId,
                    ),
                  ),
                simpleSearchTesCase =
                  SimpleSearchTestCase(
                    description =
                      "Testing that when we rename a note with an existing ID in the index," +
                        "the original note name is removed from the index and the new note name is added",
                    searchRequests =
                      listOf(
                        SimpleSearchRequestUI(baseTestNoteName),
                      ),
                    orderedNoteNames =
                      listOf(
                        "$baseTestNoteName.updated",
                      ),
                    expectedNoteNameSize = 1,
                  ),
              ),
              UpdateSearchTestCase(
                noteIDsToDelete =
                  listOf(
                    baseTestNoteId,
                  ),
                simpleSearchTesCase =
                  SimpleSearchTestCase(
                    description =
                      "Testing that when we delete a note from the index, it does not show up in " +
                        "search results",
                    searchRequests =
                      listOf(
                        SimpleSearchRequestUI(baseTestNoteName),
                      ),
                    orderedNoteNames = listOf(),
                    expectedNoteNameSize = 0,
                  ),
              ),
            )
          }

          val testCases = getUpdateSearchIndexTestCases()

          testCases.forEach { testCase ->
            describe(testCase.simpleSearchTesCase.description) {
              testCase.simpleSearchTesCase.searchRequests.forEach { request ->

                testCase.noteIDsToDelete.forEach {
                  val noteToDelete = thorgKernel.workspace().noteIdIndex.getByIdOrThrow(it)
                  thorgKernel.noteMutator.deleteNote(noteToDelete)
                }
                testCase.notesToUpdate.forEach {
                  thorgKernel.noteMutator.updateNoteContentAndWriteToFile(
                    it,
                    it.markdownContentRaw(),
                  )
                }

                delay(100.milliseconds)
                thorgKernel.awaitZeroOutstandingEventsNoMinDelay(5.seconds)

                val reply = searchProcessor.search(request)

                it("Search request string='${request.searchString}'") {
                  reply.noteBundle shouldHaveNoteNames testCase.simpleSearchTesCase.expectedNoteNames
                  reply.noteBundle shouldHaveSize testCase.simpleSearchTesCase.expectedNoteNameSize!!
                }
              }
            }
          }
        }
      }
  })
