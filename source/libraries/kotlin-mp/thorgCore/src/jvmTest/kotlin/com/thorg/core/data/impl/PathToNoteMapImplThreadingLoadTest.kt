package com.thorg.core.data.impl

import com.asgard.core.threading.parallel.runInParallelRethrowsFirstException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isLoadTestEnabled
import com.thorg.core.data.core.FakeNote
import com.thorg.testsetup.mocks.FakeVault
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalKotest::class)
class PathToNoteMapImplThreadingLoadTest :
  AsgardDescribeSpec({

    describe("PathToNoteMapImplThreadingIntegTest").config(isLoadTestEnabled()) {
      describe("fun upsertNotes(notes: List<Note>) - with multiple threads") {
        it("should correctly handle concurrent upserts with one-by-one additions") {
          val pathToNoteMap = PathToNoteMapImpl()
          val totalNotesPerThread = 2000
          val threadCount = 5

          val vault = FakeVault()

          val tasks =
            (1..threadCount).map { threadIndex ->
              suspend {
                val notes =
                  (1..totalNotesPerThread).map { noteIndex ->
                    FakeNote(
                      noteNameOriginalCase = "note_thread_${threadIndex}_$noteIndex",
                      vault = vault,
                    )
                  }
                notes.forEach { note ->
                  pathToNoteMap.upsertNotes(listOf(note))
                }
              }
            }

          tasks.runInParallelRethrowsFirstException(timeout = 30.seconds, dispatcher = Dispatchers.Default)

          val allExpectedNoteNames =
            (1..threadCount).flatMap { threadIndex ->
              (1..totalNotesPerThread).map { noteIndex ->
                "note_thread_${threadIndex}_$noteIndex"
              }
            }

          // We suppress the warning for 'filterNotNull()' as when there are threading issues
          // we can actually get 'null' values in the list that is supposed to not prevent nulls
          // from being added. Example of this can be found in the note
          // [Don't Assume Atomicity in Single Call](http://www.glassthought.com/notes/qa7wg05qb4wvffze5x0tblq)
          @Suppress("UselessCallOnCollection")
          val allActualNotes =
            pathToNoteMap
              .getNotes()
              .filterNotNull()
              .map { it.noteNameOriginalCase }

          allActualNotes.size shouldBe allExpectedNoteNames.size

          allActualNotes.shouldContainExactlyInAnyOrder(allExpectedNoteNames)
        }
      }
    }
  })
