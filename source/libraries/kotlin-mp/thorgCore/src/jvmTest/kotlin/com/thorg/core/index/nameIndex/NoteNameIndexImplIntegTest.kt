package com.thorg.core.index.nameIndex

import com.asgard.core.out.LogLevel
import com.asgard.core.threading.parallel.runInParallelRethrowsFirstException
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.FakeNote
import com.thorg.core.data.core.NoteSupportProvidersWithoutNameIndex
import com.thorg.core.index.nameIndex.extensions.assertDirectIndexDoesNotMap
import com.thorg.core.index.nameIndex.extensions.assertDirectIndexMaps
import com.thorg.core.index.nameIndex.impl.NoteNameIndexImpl
import com.thorg.testsetup.extensions.mock
import com.thorg.testsetup.mocks.FakeVault
import io.kotest.common.ExperimentalKotest
import kotlin.time.Duration.Companion.seconds

/** Also look at [NoteNameIndexImlWithKernelIntegTest] test. */
@OptIn(ExperimentalKotest::class)
class NoteNameIndexImplIntegTest :
  AsgardDescribeSpec(
    {

      describe("NoteNameIndexImplIntegTest").config(isIntegTestEnabled()) {
        it("Call delete in parallel.") {
          val index =
            NoteNameIndexImpl.standard(
              outFactory,
              NoteSupportProvidersWithoutNameIndex.mock(true),
            )

          val howManyNotes = 10
          val notes =
            List(howManyNotes) {
              val noteName = "h1.h2.h3_id_$it"
              mockNote(noteName)
            }

          index.updateIndexWithNotes(
            addedOrModifiedNotes = notes,
            deletedNotePaths = emptyList(),
          )
          index.getIndexStateForDev().assertDirectIndexMaps(notes)

          // Create a list of 5 jobs as suspend tasks to delete the note
          val tasks =
            notes.map { note ->
              suspend {
                index.updateIndexWithNotes(
                  addedOrModifiedNotes = emptyList(),
                  deletedNotePaths = listOf(note.filePath),
                )
              }
            }
          tasks.runInParallelRethrowsFirstException(timeout = 1.seconds)

          index.getIndexStateForDev().assertDirectIndexDoesNotMap(notes)
        }
      }
    },
    AsgardDescribeSpecConfig(
      afterTestLogLevelVerifyConfig = VerifyNoLinesAtOrAbove(LogLevel.WARN),
    ),
  )

private val fakeVault = FakeVault()

private fun mockNote(noteNameOriginalCase: String) =
  FakeNote(
    noteNameOriginalCase,
    fakeVault,
    false,
  )
