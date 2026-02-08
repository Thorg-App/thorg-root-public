package com.thorg.core.index.linkIndex.sanityCheck.tagLink

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.extensions.shouldHaveIncomingLinkFrom
import com.thorg.testsetup.extensions.shouldHaveOutgoingLinkTo
import com.thorg.testsetup.linkIndex.AppendType
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1", "vault-2"),
  )

@OptIn(ExperimentalKotest::class)
class SimpleVerifyTagLinkWorksIntegTest :
  ThorgKernelDescribeSpec(
    {

      describe(SimpleVerifyTagLinkWorksIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {
        // Register the event emitter with the factory. This ensures that file changes
        // made by LinkedTestNote instances are immediately propagated to the kernel
        // for processing, allowing tests to run without artificial delays.
        factory.registerEventEmitter(kernel.fileChangesEventEmitter)

        it("should correctly establish and verify a tag link between a note and a tag note") {
          // 1. Create the source note and the target "tag note".
          // A "tag note" is a regular note that represents a tag. Conventionally,
          // its name starts with "tags." (e.g., "tags.MyTag.md" for the tag #MyTag).
          val noteATestNote = factory.newTestNote(noteName = "NoteA", vaultName = "vault-1")

          val tagNoteName =
            "tags.MyTag" // The file name for the note representing this tag will be "tags.MyTag.md"

          val tagTestNote = factory.newTestNote(noteName = tagNoteName, vaultName = "vault-1")

          // 2. Add a tag link from NoteA to MyTag.
          // The `addLinkWithoutModifyingExpectedData` method, when used with `ParsedNoteLink.Type.TAG`,
          // expects the `noteName` parameter to be the full reference to the tag note (e.g., "tags.MyTag").
          // It will then derive the actual tag (e.g., "MyTag") to construct the markdown link (e.g., "#MyTag").
          noteATestNote.addLinkWithoutModifyingExpectedData(
            noteName = tagTestNote.noteName, // Pass "tags.MyTag"
            typeOfLink = ParsedNoteLink.Type.TAG,
          )

          // 3. Wait for the kernel to process file changes and update its link index.
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // 4. Fetch the notes from the kernel. This ensures we are asserting against the
          // kernel's current understanding of the notes and their links.
          val noteA = kernel.getByIdOrThrow(noteATestNote.id)
          val tagNote = kernel.getByIdOrThrow(tagTestNote.id)

          // 5. Perform assertions to verify the link.
          withClue("NoteA should have an outgoing link to the tag note (tags.MyTag)") {
            noteA.shouldHaveOutgoingLinkTo(tagNote)
            // Ensure there's exactly one outgoing link from NoteA
            noteA.outgoingLinks().unsortedLinks shouldHaveSize 1
          }

          withClue("The tag note (tags.MyTag) should have an incoming link from NoteA") {
            tagNote.shouldHaveIncomingLinkFrom(noteA)
            // Ensure there's exactly one incoming link to tagNote
            tagNote.incomingBacklinks().links shouldHaveSize 1
          }

          // Add the same note as a wiki link
          noteATestNote.addLinkWithoutModifyingExpectedData(
            noteName = tagTestNote.noteName, // Pass "tags.MyTag"
            typeOfLink = ParsedNoteLink.Type.WIKI,
            appendType = AppendType.NEWLINE,
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          withClue("NoteA should have 2 outgoing links one for wiki link one for tag") {
            noteA.shouldHaveOutgoingLinkTo(tagNote)

            noteA.outgoingLinks().size shouldBe 2
            noteA.outgoingLinks().forEach {
              it.directTargets.size() shouldBe 1
              it.directTargets.ids().first() shouldBe tagNote.id
            }
          }
        }
      }
    },
    // Configure the ThorgKernelDescribeSpec for integration testing, using the workspace
    // directory provided by the LinkTestNoteFactory.
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )
