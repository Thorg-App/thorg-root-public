package com.thorg.core.index.linkIndex.backlink.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class IncomingBacklinksIndexImplTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(IncomingBacklinksIndexImplTest::class)

      describe(IncomingBacklinksIndexImplTest::class.simpleName!!).config(isIntegTestEnabled()) {

        val noteIdIndex = kernel.workspace().noteIdIndex

        describe("GIVEN two notes where source links to target") {
          val targetNote = kernel.testNoteFactory.createTestNote("target_basic", "Target note content - original")
          val sourceNote =
            kernel.testNoteFactory.createTestNote(
              "source_basic",
              "Source note content - original with [[target_basic]] link",
            )

          describe("WHEN source note content is updated") {
            val updatedSourceContent = "Source note content - UPDATED with [[target_basic]] link"
            sourceNote.updateContent(updatedSourceContent)

            describe("THEN target note in IncomingBacklinksIndex should have updated backlink content") {
              val incomingBacklinksIndex = kernel.internalObjects().incomingBacklinksIndex
              val backlinksToTarget = incomingBacklinksIndex.getBacklinksTargeting(targetNote.note.id)

              it("should contain the backlink from source to target") {
                backlinksToTarget.size shouldBe 1
                val firstBacklink = backlinksToTarget.first()
                firstBacklink.originId shouldBe sourceNote.note.id
                firstBacklink.directTargets.containsId(targetNote.note.id) shouldBe true
              }

              it("origin note in backlink should have updated content (this might fail due to stale data)") {
                // This test exposes the stale content issue in incoming backlinks
                val firstBacklink = backlinksToTarget.first()
                // The origin note stored in the backlink might have stale content
                noteIdIndex.getByIdOrThrow(firstBacklink.originId).markdownContentRaw() shouldBe updatedSourceContent
              }

              it("direct query should return updated content") {
                // This should always pass as it queries the search index directly
                val directQuery = noteIdIndex.getById(sourceNote.note.id)
                directQuery?.markdownContentRaw() shouldBe updatedSourceContent
              }
            }
          }
        }

        describe("GIVEN note A embeds note B (similar to bug scenario)") {
          val noteB = kernel.testNoteFactory.createTestNote("noteB_embed", "Note B content - original")
          val noteA = kernel.testNoteFactory.createTestNote("noteA_embed", "Note A content with ![[noteB_embed]]")

          describe("WHEN origin note A is updated") {
            val updatedContentA = "Note A content UPDATED with ![[noteB_embed]]"
            noteA.updateContent(updatedContentA)

            describe("THEN getting backlinks to B should reflect A's updated content") {
              val incomingBacklinksIndex = kernel.internalObjects().incomingBacklinksIndex
              val backlinksToB = incomingBacklinksIndex.getBacklinksTargeting(noteB.note.id)

              it("should contain embed backlink from A to B") {
                backlinksToB.size shouldBe 1
                val firstBacklink = backlinksToB.first()
                firstBacklink.isEmbed shouldBe true
                firstBacklink.originId shouldBe noteA.note.id
                firstBacklink.directTargets.containsId(noteB.note.id) shouldBe true
              }

              it("origin note in backlink should have updated content (this might fail due to stale data)") {
                // This test specifically checks if the origin note stored in the backlink has stale content
                val firstBacklink = backlinksToB.first()
                noteIdIndex.getByIdOrThrow(firstBacklink.originId).markdownContentRaw() shouldBe updatedContentA
              }

              it("direct query should return updated content for A") {
                // This should always pass as it queries the search index directly
                val directQuery = noteIdIndex.getById(noteA.note.id)
                directQuery?.markdownContentRaw() shouldBe updatedContentA
              }
            }
          }

          describe("WHEN target note B is updated") {
            val updatedContentB = "Note B content - UPDATED"
            noteB.updateContent(updatedContentB)

            describe("THEN getting backlinks to B should still work correctly") {
              val incomingBacklinksIndex = kernel.internalObjects().incomingBacklinksIndex
              val backlinksToB = incomingBacklinksIndex.getBacklinksTargeting(noteB.note.id)

              it("should still contain embed backlink from A to B") {
                backlinksToB.size shouldBe 1
                val firstBacklink = backlinksToB.first()
                firstBacklink.isEmbed shouldBe true
                firstBacklink.originId shouldBe noteA.note.id
                firstBacklink.directTargets.containsId(noteB.note.id) shouldBe true
              }

              it("when resolving target notes through DirectTargets, should get updated content") {
                // This test might expose the issue if DirectTargets returns stale notes
                val firstBacklink = backlinksToB.first()
                val targetNotes = firstBacklink.directTargets.notes(noteIdIndex)
                targetNotes.size shouldBe 1
                targetNotes.first().markdownContentRaw() shouldBe updatedContentB
              }

              /** [Indicative of Race](thorg://notes/uvmb4ixxysk143reqgi5bxi) */
              @AnchorPoint("anchor_point.Lo6uQUzLKVcFq0FrsQgLZi39")
              it("direct query should return updated content for B") {
                val directQuery = noteIdIndex.getById(noteB.note.id)
                directQuery?.markdownContentRaw() shouldBe updatedContentB
              }
            }
          }
        }

        describe("GIVEN multiple notes linking to same target") {
          val targetNote = kernel.testNoteFactory.createTestNote("target_multi", "Target note content")
          val sourceNote1 = kernel.testNoteFactory.createTestNote("source1_multi", "Source 1 content with [[target_multi]] link")
          val sourceNote2 = kernel.testNoteFactory.createTestNote("source2_multi", "Source 2 content with [[target_multi]] link")

          describe("WHEN one source note is updated") {
            val updatedSource1Content = "Source 1 content UPDATED with [[target_multi]] link"
            sourceNote1.updateContent(updatedSource1Content)

            describe("THEN target should have backlinks from both sources with correct content") {
              val incomingBacklinksIndex = kernel.internalObjects().incomingBacklinksIndex
              val backlinksToTarget = incomingBacklinksIndex.getBacklinksTargeting(targetNote.note.id)

              it("should have backlinks from both sources") {
                backlinksToTarget.size shouldBe 2
                val originIds = backlinksToTarget.map { it.originId }.toSet()
                originIds shouldBe setOf(sourceNote1.note.id, sourceNote2.note.id)
              }

              it("updated source should have updated content in backlink") {
                val backlinksFromSource1 = backlinksToTarget.filter { it.originId == sourceNote1.note.id }
                backlinksFromSource1.size shouldBe 1
                noteIdIndex.getByIdOrThrow(backlinksFromSource1.first().originId).markdownContentRaw() shouldBe updatedSource1Content
              }

              it("non-updated source should have original content in backlink") {
                val backlinksFromSource2 = backlinksToTarget.filter { it.originId == sourceNote2.note.id }
                backlinksFromSource2.size shouldBe 1
                noteIdIndex.getByIdOrThrow(backlinksFromSource2.first().originId).markdownContentRaw() shouldBe
                  "Source 2 content with [[target_multi]] link"
              }
            }
          }
        }

        describe("GIVEN note with link that gets removed") {
          val targetNote = kernel.testNoteFactory.createTestNote("target_removed", "Target note content")
          val sourceNote = kernel.testNoteFactory.createTestNote("source_removed", "Source content with [[target_removed]] link")

          describe("WHEN source note is updated to remove the link") {
            val updatedSourceContent = "Source content UPDATED without any links"
            sourceNote.updateContent(updatedSourceContent)

            describe("THEN target should have no backlinks from source") {
              val incomingBacklinksIndex = kernel.internalObjects().incomingBacklinksIndex
              val backlinksToTarget = incomingBacklinksIndex.getBacklinksTargeting(targetNote.note.id)

              it("should have no backlinks to target") {
                backlinksToTarget.size shouldBe 0
              }
            }
          }
        }

        describe("GIVEN note with link that gets changed to different target") {
          val originalTarget = kernel.testNoteFactory.createTestNote("originalTarget_changed", "Original target content")
          val newTarget = kernel.testNoteFactory.createTestNote("newTarget_changed", "New target content")
          val sourceNote = kernel.testNoteFactory.createTestNote("source_changed", "Source content with [[originalTarget_changed]] link")

          describe("WHEN source note is updated to link to different target") {
            val updatedSourceContent = "Source content UPDATED with [[newTarget_changed]] link"
            sourceNote.updateContent(updatedSourceContent)

            describe("THEN backlinks should be updated correctly") {
              val incomingBacklinksIndex = kernel.internalObjects().incomingBacklinksIndex
              val backlinksToOriginal = incomingBacklinksIndex.getBacklinksTargeting(originalTarget.note.id)
              val backlinksToNew = incomingBacklinksIndex.getBacklinksTargeting(newTarget.note.id)

              it("should have no backlinks to original target") {
                backlinksToOriginal.size shouldBe 0
              }

              it("should have backlink to new target") {
                backlinksToNew.size shouldBe 1
                val backlink = backlinksToNew.first()
                backlink.originId shouldBe sourceNote.note.id
                backlink.directTargets.containsId(newTarget.note.id) shouldBe true
              }

              it("backlink should have updated content") {
                val backlink = backlinksToNew.first()
                noteIdIndex.getByIdOrThrow(backlink.originId).markdownContentRaw() shouldBe updatedSourceContent
              }
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
