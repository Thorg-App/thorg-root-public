package com.thorg.mutate

import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.kernel.search
import com.thorg.core.mutate.NoteMutator
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.extensions.shouldBeEmpty
import com.thorg.testsetup.extensions.shouldNotBeEmpty
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.equals.shouldBeEqual

@OptIn(ExperimentalKotest::class)
class NoteMutatorIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(NoteMutatorIntegTest::class)

      describe("NoteMutatorIntegTest").config(isIntegTestEnabled()) {

        it("[NoteMutatorIntegTest] - createNewNote") {
          val newlyCreatedNote =
            kernel.createNewNote(
              noteName = "testNote_brandNew1",
              noteContent = "testNote-content-brandNew1",
              frontMatter = FrontMatter(InternalYamlMap(emptyMap())),
              vault = kernel.workspace().getVaults().first(),
              eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
            )

          kernel.awaitZeroOutstandingEventsWithoutDelay()
          kernel.asserter.assertSearchableById(newlyCreatedNote.id)
        }

        it("[NoteMutatorIntegTest] - updateNoteContentAndWriteToFile") {
          val noteToUpdate =
            kernel.createNewNote(
              noteName = "testNote_updateNoteContentAndWriteToFile",
              noteContent = "original-content-1",
              frontMatter = FrontMatter(InternalYamlMap(emptyMap())),
              vault = kernel.workspace().getVaults().first(),
              eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
            )

          kernel.awaitZeroOutstandingEventsWithMinDelay()
          val newContent = "updateNoteContentAndWriteToFile-content-update2"

          kernel.search(SimpleSearchRequestUI(newContent)).noteBundle.shouldBeEmpty()

          kernel.workspace().noteMutator.updateNoteContentAndWriteToFile(
            noteToUpdate,
            newMarkdownContent = newContent,
            eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()
          val bundleAfterUpdate = kernel.search(SimpleSearchRequestUI(newContent)).noteBundle
          bundleAfterUpdate.shouldNotBeEmpty()
          bundleAfterUpdate.asNotes().first().id shouldBeEqual noteToUpdate.id
        }

        it("[NoteMutatorIntegTest] - writeToFile") {
          val noteToUpdate =
            kernel.createNewNote(
              noteName = "testNote_writeToFile",
              noteContent = "original-content-1",
              frontMatter = FrontMatter(InternalYamlMap(emptyMap())),
              vault = kernel.workspace().getVaults().first(),
              eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
            )

          kernel.awaitZeroOutstandingEventsWithMinDelay()
          val newContent = "writeToFile-testNote-content-update2"

          noteToUpdate.setMarkdownContentRawInMemory(newContent)
          kernel.search(SimpleSearchRequestUI(newContent)).noteBundle.shouldBeEmpty()

          kernel.workspace().noteMutator.writeToFile(
            noteToUpdate,
            eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()
          val bundleAfterUpdate = kernel.search(SimpleSearchRequestUI(newContent)).noteBundle
          bundleAfterUpdate.shouldNotBeEmpty()
          bundleAfterUpdate.asNotes().first().id shouldBeEqual noteToUpdate.id
        }

        it("[NoteMutatorIntegTest] - deleteNote") {
          val note =
            kernel.createNewNote(
              noteName = "testNote_deleteNote",
              noteContent = "originalContentOfNoteToBeDeleted",
              frontMatter = FrontMatter(InternalYamlMap(emptyMap())),
              vault = kernel.workspace().getVaults().first(),
              eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
            )
          kernel.awaitZeroOutstandingEventsWithMinDelay()
          kernel.asserter.assertSearchableById(note.id)

          kernel.workspace().noteMutator.deleteNote(
            note,
            eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
          )
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          kernel.asserter.assertNotSearchableById(note.id)
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
