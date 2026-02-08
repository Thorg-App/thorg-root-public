package com.thorg.core.kernel.kernelLifeCycle.close

import com.asgard.core.util.uuidFactory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.Note
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.kernel.search
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.TestWorkspaceCreator
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

/**
 * Integration test validating notes deleted while Thorg kernel is closed
 * are properly removed from the index when kernel restarts.
 */
@OptIn(ExperimentalKotest::class)
class NotesDeletedWhileThorgWasClosedIntegTest :
  AsgardDescribeSpec({

    describe("GIVEN running Thorg Kernel on new workspace").config(isIntegTestEnabled()) {
      val createdWorkspace =
        TestWorkspaceCreator
          .instance()
          .createNewWorkspaceWith1VaultPopulated(
            "NotesDeletedWhileThorgWasClosedIntegTest",
            howManyNotes = 0,
          )
      val workspace = createdWorkspace.workspace

      val kernel =
        ThorgKernelTestSetup.startKernelWaitFor(
          workspace,
          listOf(WorkspaceStateMarker.SearchIsReady),
          thorgTestContext = ThorgTestContext.empty(),
        )

      val uuid1 = uuidFactory().randomUUID().toString()
      val uuid2 = uuidFactory().randomUUID().toString()

      lateinit var note1: Note
      lateinit var note2: Note

      // Holder for kernel2 to enable cleanup in afterSpec
      data class Kernel2Holder(
        var kernel: ThorgKernelForTests? = null,
      )

      val kernel2Holder = Kernel2Holder()

      describe("AND create note-1 and note-2 with UUID content") {
        note1 = kernel.createNewNote(noteName = "note-1", noteContent = uuid1)
        note2 = kernel.createNewNote(noteName = "note-2", noteContent = uuid2)
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        describe("Sanity-Check") {
          it("query note-1 UUID returns results") {
            kernel
              .search(SimpleSearchRequestUI(uuid1))
              .noteBundle
              .asNotes()
              .size shouldBe 1
          }

          it("query note-2 UUID returns results") {
            kernel
              .search(SimpleSearchRequestUI(uuid2))
              .noteBundle
              .asNotes()
              .size shouldBe 1
          }

          it("RawIndexAsserter finds note-1 by id") {
            kernel.rawIndexAsserter.assertContainsNoteId(note1.id)
          }

          it("RawIndexAsserter finds note-2 by id") {
            kernel.rawIndexAsserter.assertContainsNoteId(note2.id)
          }
        }

        describe("AND kernel is closed AND note-1 file is DELETED while kernel is closed") {
          kernel.close()
          note1.file.delete()

          describe("AND new kernel started on same workspace") {
            kernel2Holder.kernel =
              ThorgKernelTestSetup.startKernelWaitFor(
                workspace,
                listOf(WorkspaceStateMarker.SearchIsReady),
                thorgTestContext = ThorgTestContext.empty(),
              )
            val kernel2 = kernel2Holder.kernel!!

            describe("validate note-2 is still present") {
              it("query for note-2 UUID returns results") {
                kernel2
                  .search(SimpleSearchRequestUI(uuid2))
                  .noteBundle
                  .asNotes()
                  .size shouldBe 1
              }

              it("RawIndexAsserter finds note-2 by id") {
                kernel2.rawIndexAsserter.assertContainsNoteId(note2.id)
              }
            }

            describe("validate note-1 is NOT present") {
              it("query for note-1 UUID returns no results") {
                kernel2
                  .search(SimpleSearchRequestUI(uuid1))
                  .noteBundle
                  .asNotes()
                  .shouldBeEmpty()
              }

              it("RawIndexAsserter asserts note-1 id is not present") {
                kernel2.rawIndexAsserter.assertDoesNotContainNoteId(note1.id)
              }
            }
          }
        }
      }

      afterSpec {
        kernel2Holder.kernel?.close()
      }
    }
  })
