package com.thorg.core.index.linkIndex.linkRobustness

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.index.linkIndex.shouldBeEmpty // For UnresolvedLinksIndex.shouldBeEmpty()
import com.thorg.core.index.linkIndex.shouldBeEmtpy // For IncomingBacklinksIndex and OutgoingLinksIndex
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty // For List/Set.shouldBeEmpty()

// Factory setup outside the class for the config lambda
private val factory = LinkTestNoteFactory.standard(vaultNamesToPrecreate = listOf("default-vault"))

@OptIn(ExperimentalKotest::class)
class MalformedLinksAreIgnoredByResolutionIndexesIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe(
        "Scenario: Links like [[]], ![[]], # (empty tag), [[ ]] (target is whitespace)" +
          "Expected: Graceful handling – all of these should NOT show up resolved, or unresolved indexes, they should not be seen as links.",
      ).config(enabledIf = { isIntegTestEnabled() }) {
        factory.registerEventEmitter(kernel.fileChangesEventEmitter)

        // GIVEN: A note with various malformed link syntaxes
        val noteName = "MalformedLinksNote"
        val vaultName = "default-vault"
        val markdownWithMalformedLinks =
          """
          This note contains various malformed link syntaxes.

          1. Empty wikilink: [[]]
          2. Empty embed: ![[]]
          3. Hash only (not a tag according to spec requiring letter after #): #
          4. Hash followed by space (not a tag): # 
          5. Wikilink with only space: [[ ]]
          6. Wikilink with multiple spaces: [[   ]]
          7. Embed with only space: ![[ ]]
          8. Embed with multiple spaces: ![[   ]]
          9. Wikilink with only tab: [[	]]
          10. Embed with only tab: ![[	]]

          Some surrounding text to ensure parsing context.
          Another line of text.
          """.trimIndent()

        val testNoteSetup =
          factory.newTestNote(
            noteName = noteName,
            vaultName = vaultName,
            markdownContent = markdownWithMalformedLinks,
          )

        // WHEN: The kernel processes the note creation/modification
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        // THEN: The note should have no recognized outgoing links (neither resolved nor unresolved)
        val actualNote = kernel.getByIdOrThrow(testNoteSetup.id)

        it("THEN the note itself should report no outgoing links (resolved, unresolved, or total)") {
          withClue(
            "Note '${actualNote.noteNameOriginalCase}' (ID: ${actualNote.id}) with content:\n${actualNote.markdownContentRaw()}",
          ) {
            actualNote.outgoingLinks().sortedLinks.shouldBeEmpty()
          }
        }

        it("THEN the global link indexes should remain empty or unaffected by these malformed constructs") {
          withClue("Check global UnresolvedLinksIndex") {
            kernel.internalObjects().unresolvedLinksIndex.shouldBeEmpty()
          }
          withClue("Check global IncomingBacklinksIndex") {
            // No valid links created means no targets, hence no backlinks can be formed.
            kernel.internalObjects().incomingBacklinksIndex.shouldBeEmtpy()
          }
          withClue("Check global OutgoingLinksIndex") {
            // If this is the only note, or no other notes have links, the entire index should be empty.
            // If the note exists in the index but has an empty set of links, toMap() would not be empty.
            // However, actualNote.outgoingLinks().links.shouldBeEmpty() already confirms the note's state.
            // The .shouldBeEmtpy() extension for OutgoingLinksIndex checks if its internal map is empty.
            // This is a strong check that no entries were made at all.
            kernel.internalObjects().outgoingLinksIndex.shouldBeEmtpy()
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )
