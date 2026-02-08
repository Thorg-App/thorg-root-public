package com.thorg.core.graph.traverserL1

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.parse.data.ParsedNoteLink.Type.EMBED
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

@OptIn(ExperimentalKotest::class)
class TraverserDescendentsWithEmbedsIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(TraverserDescendentsWithEmbedsIntegTest::class)

      describe("GIVEN hierarchy like in [DescendentsWithEmbedsTraverser](thorg://notes/n2ofbfkzog3oroq1ixbfit6) diagram").config(
        isIntegTestEnabled(),
      ) {

        val h1 = kernel.testNoteFactory.createTestNote("H1")
        val h2i = h1.createChildNote("H2-I") // Creates note "H1.H2-I"
        val h3i = h2i.createChildNote("H3-I") // Creates note "H1.H2-I.H3-I"
        val h4i = h3i.createChildNote("H4-I") // Creates note "H1.H2-I.H3-I.H4-I"
        val h4ii = h3i.createChildNote("H4-II") // Creates note "H1.H2-I.H3-I.H4-II"

        val h2ii = h1.createChildNote("H2-II") // Creates note "H1.H2-II"
        val h3ii = h2ii.createChildNote("H3-II") // Creates note "H1.H2-II.H3-II"

        // Create notes N1 and N2, and set up embeds
        // N1 embeds H3-I. The full name of H3-I is h3i.note.noteNameOriginalCase.
        val n1 = kernel.testNoteFactory.createTestNote(name = "N1")

        // N2 is a simple note, embedded by H1.
        val n2 = kernel.testNoteFactory.createTestNote("N2")

        h1.addLinkAsNewLineTo(n1, linkType = EMBED)
        h1.addLinkAsNewLineTo(n2, linkType = EMBED)

        n1.addLinkAsNewLineTo(h3i, linkType = EMBED)

        describe("WHEN we get descendentsWithEmbeds") {

          val results = kernel.workspace().traverser().descendentsWithEmbeds(h1.note)

          it("top level note is first") {
            results.first().noteNameLowercase shouldBe h1.note.noteNameLowercase
          }

          it("embeds follow top level note") {
            results[1].noteNameLowercase shouldBe n1.note.noteNameLowercase
            results[2].noteNameLowercase shouldBe n2.note.noteNameLowercase
          }

          it("H3-I does not follow embeds as its in descendent tree, imidiate children follow embeds") {
            results[3].noteNameLowercase shouldBe h2i.note.noteNameLowercase
          }

          it("We should have DFS order hence descendents of h3i are followed by its children") {
            results[4].noteNameLowercase shouldBe h3i.note.noteNameLowercase
            results[5].noteNameLowercase shouldBe h4i.note.noteNameLowercase
            results[6].noteNameLowercase shouldBe h4ii.note.noteNameLowercase
          }

          it("Finally right side of the tree is explored") {
            results[7].noteNameLowercase shouldBe h2ii.note.noteNameLowercase
            results[8].noteNameLowercase shouldBe h3ii.note.noteNameLowercase
          }
          it("There is no extra elements or duplicates") {
            results.size shouldBe 9
          }
        }
      }

      describe(
        "GIVEN a note hierarchy with embeds similar to bug report [BUG-stale-state-when-getting-descendents](thorg://notes/jyqc6lctexeh2aa0mj8zwyu)",
      ).config(
        isIntegTestEnabled(),
      ) {
        // Create target note (similar to y2d75yl7ozrc8heljf8aemj in bug report)
        val targetNote = kernel.testNoteFactory.createTestNote("hi", "HI1")

        // Create transcluded notes (similar to uqubs0cs8389arjy2m6z407 in bug report)
        val transludedNote1 = kernel.testNoteFactory.createTestNote("now.hi2", "hi2 - content-original")
        val transludedNote3 = kernel.testNoteFactory.createTestNote("now.hi3", "hi3 - content-original")

        // Add embeds to target note
        targetNote.addLinkAsNewLineTo(transludedNote1, linkType = EMBED)
        targetNote.addLinkAsNewLineTo(transludedNote3, linkType = EMBED)

        describe("WHEN transcluded note is updated") {
          // Update the transcluded note content (simulating the bug scenario)
          val updatedContent = "hi3 - content-updated - 2"
          transludedNote3.updateContent(updatedContent)

          describe("THEN descendentsWithEmbeds should return updated content") {
            val results = kernel.workspace().traverser().descendentsWithEmbeds(targetNote.note)

            it("should contain all expected notes") {
              results.size shouldBe 3 // targetNote + 2 embedded notes
            }

            it("should return target note first") {
              results[0].noteNameLowercase shouldBe targetNote.note.noteNameLowercase
            }

            it("should contain embedded notes") {
              results.any { it.noteNameLowercase == transludedNote1.note.noteNameLowercase } shouldBe true
              results.any { it.noteNameLowercase == transludedNote3.note.noteNameLowercase } shouldBe true
            }

            it("should have updated content for modified transcluded note") {
              val transcludedNote3FromResults =
                results.find {
                  it.noteNameLowercase == transludedNote3.note.noteNameLowercase
                }

              transcludedNote3FromResults shouldNotBe null
              transcludedNote3FromResults?.markdownContentRaw() shouldBe updatedContent
            }

            it("direct note query should also return updated content") {
              // This simulates thorg_cli.notes.by_id which returned up-to-date data
              val directQuery = kernel.workspace().noteIdIndex.getById(transludedNote3.note.id)
              directQuery shouldNotBe null
              directQuery?.markdownContentRaw() shouldBe updatedContent
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
