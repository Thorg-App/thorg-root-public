package com.thorg.core.index.linkIndex.outgoing.impl

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class OutgoingLinksIndexImplIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(OutgoingLinksIndexImplIntegTest::class)

      describe(OutgoingLinksIndexImplIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        val noteIdIndex = kernel.workspace().noteIdIndex

        describe("GIVEN two notes where source links to target") {
          val targetNote = kernel.testNoteFactory.createTestNote("target", "Target note content - original")
          val sourceNote =
            kernel.testNoteFactory.createTestNote("source", "Source note content - original with [[target]] link")

          describe("WHEN source note content is updated") {
            val updatedSourceContent = "Source note content - UPDATED with [[target]] link"
            sourceNote.updateContent(updatedSourceContent)

            describe("THEN origin note in OutgoingLinksIndex should have updated content") {
              val outgoingLinksIndex = kernel.internalObjects().outgoingLinksIndex
              val linksFromSource = outgoingLinksIndex.getOutgoingLinks(sourceNote.note.id)

              it("should still contain the link from source to target") {
                linksFromSource.size shouldBe 1
                val firstLink = linksFromSource.resolved.first()
                firstLink.directTargets.containsId(targetNote.note.id) shouldBe true
              }

              it("origin note in EvaluatedNoteLink should have updated content (this might fail due to stale data)") {
                // This test exposes the stale content issue
                val firstLink = linksFromSource.resolved.first()

                // The origin note stored in the link might have stale content
                noteIdIndex
                  .getByIdOrThrow(firstLink.originId)
                  .markdownContentRaw() shouldBe updatedSourceContent
              }

              it("direct query should return updated content") {
                // This should always pass as it queries the search index directly
                val directQuery = kernel.workspace().noteIdIndex.getById(sourceNote.note.id)
                directQuery?.markdownContentRaw() shouldBe updatedSourceContent
              }
            }
          }
        }

        describe("GIVEN note A embeds note B (similar to bug scenario)") {
          val noteA = kernel.testNoteFactory.createTestNote("noteA", "Note A content with ![[noteB]]")
          val noteB = kernel.testNoteFactory.createTestNote("noteB", "Note B content - original")

          describe("WHEN embedded note B is updated") {
            val updatedContentB = "Note B content - UPDATED"
            noteB.updateContent(updatedContentB)

            describe("THEN getting outgoing links from A should reflect B's updated content") {
              val outgoingLinksIndex = kernel.internalObjects().outgoingLinksIndex
              val linksFromA = outgoingLinksIndex.getOutgoingLinks(noteA.note.id)

              it("should contain embed link from A to B") {
                linksFromA.size shouldBe 1
                val firstLink = linksFromA.resolved.first()
                firstLink.isEmbed shouldBe true
                firstLink.directTargets.containsId(noteB.note.id) shouldBe true
              }

              it("origin note in link should still be A") {
                val firstLink = linksFromA.resolved.first()
                firstLink.originId shouldBe noteA.note.id
              }

              it("when resolving target notes through DirectTargets, should get updated content") {
                // This test might expose the issue if DirectTargets returns stale notes
                val firstLink = linksFromA.resolved.first()
                val targetNotes = firstLink.directTargets.notes(kernel.workspace().noteIdIndex)
                targetNotes.size shouldBe 1
                targetNotes.first().markdownContentRaw() shouldBe updatedContentB
              }

              it("direct query should return updated content for B") {
                val directQuery = kernel.workspace().noteIdIndex.getById(noteB.note.id)
                directQuery?.markdownContentRaw() shouldBe updatedContentB
              }
            }
          }

          describe("WHEN origin note A is updated") {
            val updatedContentA = "Note A content UPDATED with ![[noteB]]"
            noteA.updateContent(updatedContentA)

            describe("THEN origin note in OutgoingLinksIndex should have updated content") {
              val outgoingLinksIndex = kernel.internalObjects().outgoingLinksIndex
              val linksFromA = outgoingLinksIndex.getOutgoingLinks(noteA.note.id)

              it("should still contain embed link from A to B") {
                linksFromA.size shouldBe 1
                val firstLink = linksFromA.resolved.first()
                firstLink.isEmbed shouldBe true
                firstLink.directTargets.containsId(noteB.note.id) shouldBe true
              }

              it("origin note in EvaluatedNoteLink should have updated content (this might fail due to stale data)") {
                // This test specifically checks if the origin note stored in the link has stale content
                val firstLink = linksFromA.resolved.first()
                noteIdIndex.getByIdOrThrow(firstLink.originId).markdownContentRaw() shouldBe updatedContentA
              }

              it("direct query should return updated content for A") {
                // This should always pass as it queries the search index directly
                val directQuery = noteIdIndex.getById(noteA.note.id)
                directQuery?.markdownContentRaw() shouldBe updatedContentA
              }
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
