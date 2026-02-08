package com.thorg.core.index

import com.asgard.core.extensions.onlyOneOrThrow
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.FilterNotesStartWith
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.describeSpec.thorgKernelForTestsFactory
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.kernelForTest.testNote.TestNote
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

/**
 * Tests that [NoteIdIndex] is able to have stub notes in it.
 *
 * Related issue why we need stub notes in the index:
 * [stub-ids-are-not-in-note-idx](thorg://notes/qgknymyoiujg1hhf8xm7t08)
 *
 * Tests that [NoteIdIndex](thorg://notes/ouzye6vjtp9o8ujrtz3uyqk) is able
 * to handle [Stub Note](thorg://notes/dnlltvp0top7xbckks6bikx) properly.
 * */
@OptIn(ExperimentalKotest::class)
class NoteIdIndexImplStubRelatedIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(NoteIdIndexImplStubRelatedIntegTest::class)

      describe(NoteIdIndexImplStubRelatedIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        val noteIdIndex = kernel.workspace().noteIdIndex

        describe("GIVEN a note with stubs in hierarchy prior to initialization") {
          // parent -> stub1 -> stub2 -> leaf
          val leaf = kernel.getByIdOrThrow("1jskrl7m0x6k0pzc3htktwp")
          val stub2 = leaf.parents().onlyOneOrThrow()
          val stub1 = stub2.parents().onlyOneOrThrow()
          val factory = kernel.testNoteFactory

          // This will be initialized in the "delete stub1" describe block
          lateinit var realNoteReplacingStub1: TestNote

          describe("THEN we can sanity test that the hierarchy has stubs and leaf node") {
            it("stub1 is stub") {
              stub1.isStub shouldBe true
            }

            it("stub2 is stub") {
              stub2.isStub shouldBe true
            }

            it("stub1 parent is not a stub") {
              stub1.parents().onlyOneOrThrow().isStub shouldBe false
            }
          }

          describe("THEN we are able to get stub notes from note id index") {
            it("stub1 should be retrievable from note id index") {
              val retrievedStub1 = noteIdIndex.getById(stub1.id)

              retrievedStub1?.id shouldBe stub1.id
              retrievedStub1?.isStub shouldBe true
              retrievedStub1?.noteNameLowercase shouldBe stub1.noteNameLowercase
            }

            it("stub2 should be retrievable from note id index") {
              val retrievedStub2 = noteIdIndex.getById(stub2.id)

              retrievedStub2?.id shouldBe stub2.id
              retrievedStub2?.isStub shouldBe true
              retrievedStub2?.noteNameLowercase shouldBe stub2.noteNameLowercase
            }
          }

          describe("WHEN we delete stub1 note by adding a real note") {
            realNoteReplacingStub1 =
              factory.createTestNote(
                vault = stub1.vault,
                name = stub1.noteNameOriginalCase,
                markdownRawContent = "# Real Note\n\nThis replaces stub1",
              )

            kernel.awaitZeroOutstandingEventsWithoutDelay()

            it("THEN stub1 should be gone from note id index after being replaced by real note") {
              val retrievedNote = noteIdIndex.getById(stub1.id)

              retrievedNote shouldBe null
            }

            it("THEN stub2 should have a real note as parent now") {
              val updatedStub2 = noteIdIndex.getById(stub2.id)
              updatedStub2 shouldNotBe null
              val parentsOfStub2 = updatedStub2?.parents() ?: emptyList()

              parentsOfStub2.size shouldBe 1
              parentsOfStub2.first().isStub shouldBe false
              parentsOfStub2.first().noteNameOriginalCase shouldBe realNoteReplacingStub1.note.noteNameOriginalCase

              parentsOfStub2.first().id shouldBe realNoteReplacingStub1.note.id
            }

            it("THEN we should be able to get new real note from note id idx") {
              val retrievedRealNote = noteIdIndex.getById(realNoteReplacingStub1.note.id)

              retrievedRealNote?.id shouldBe realNoteReplacingStub1.note.id
              retrievedRealNote?.isStub shouldBe false
              retrievedRealNote?.noteNameLowercase shouldBe realNoteReplacingStub1.note.noteNameLowercase
            }
          }

          describe("WHEN delete stub2 by deleting the leaf note") {
            kernel.workspace().noteMutator.deleteNote(leaf)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            it("THEN note that replaced stub1 should have no children now") {
              val realNote = noteIdIndex.getByIdOrThrow(realNoteReplacingStub1.note.id)

              val children = realNote.children()
              children.size shouldBe 0
            }

            it("THEN stub2 should not be in note id index") {
              val retrievedStub2 = noteIdIndex.getById(stub2.id)

              retrievedStub2 shouldBe null
            }

            it("Leaf note should be gone from note id index") {
              val retrievedLeaf = noteIdIndex.getById(leaf.id)

              retrievedLeaf shouldBe null
            }
          }
        }

        describe("GIVEN that we added stub hierarchy after initialization") {
          kernel.createNewNote("post-init-stub-test-case")
          val postInitLeaf = kernel.createNewNote("post-init-stub-test-case.stub-1.stub-2.leaf")

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // post-init-stub-test-case -> stub-1 -> stub-2 -> leaf
          val postInitStub2 = postInitLeaf.parents().onlyOneOrThrow()
          val postInitStub1 = postInitStub2.parents().onlyOneOrThrow()
          val factory = kernel.testNoteFactory

          // This will be initialized in the "delete stub1" describe block
          lateinit var postInitRealNoteReplacingStub1: TestNote

          describe("WHEN we add a new hierarchy with stubs") {
            describe("THEN we can sanity test that the hierarchy has stubs and leaf node") {
              it("postInitStub1 is stub") {
                postInitStub1.isStub shouldBe true
              }

              it("postInitStub2 is stub") {
                postInitStub2.isStub shouldBe true
              }

              it("postInitStub1 parent is not a stub") {
                postInitStub1.parents().onlyOneOrThrow().isStub shouldBe false
              }
            }

            describe("THEN we are able to get stub notes from note id index") {
              it("post-init stub1 should be retrievable from note id index") {
                val retrievedStub1 = noteIdIndex.getById(postInitStub1.id)

                retrievedStub1?.id shouldBe postInitStub1.id
                retrievedStub1?.isStub shouldBe true
                retrievedStub1?.noteNameLowercase shouldBe postInitStub1.noteNameLowercase
              }

              it("post-init stub2 should be retrievable from note id index") {
                val retrievedStub2 = noteIdIndex.getById(postInitStub2.id)

                retrievedStub2?.id shouldBe postInitStub2.id
                retrievedStub2?.isStub shouldBe true
                retrievedStub2?.noteNameLowercase shouldBe postInitStub2.noteNameLowercase
              }
            }

            describe("WHEN we delete post-init stub1 note by adding a real note (replace stub with note)") {
              postInitRealNoteReplacingStub1 =
                factory.createTestNote(
                  vault = postInitStub1.vault,
                  name = postInitStub1.noteNameOriginalCase,
                  markdownRawContent = "# Real Note Post Init\n\nThis replaces post-init stub1",
                )

              kernel.awaitZeroOutstandingEventsWithoutDelay()

              it("THEN post-init stub1 should be gone from note id index after being replaced by real note") {
                val retrievedNote = noteIdIndex.getById(postInitStub1.id)

                retrievedNote shouldBe null
              }

              it("THEN post-init stub2 should have a real note as parent now") {
                val updatedStub2 = noteIdIndex.getById(postInitStub2.id)
                updatedStub2 shouldNotBe null
                val parentsOfStub2 = updatedStub2?.parents() ?: emptyList()

                parentsOfStub2.size shouldBe 1
                parentsOfStub2.first().isStub shouldBe false
                parentsOfStub2.first().id shouldBe postInitRealNoteReplacingStub1.note.id
              }

              it("THEN we should be able to get new real note from note id idx") {
                val retrievedRealNote = noteIdIndex.getById(postInitRealNoteReplacingStub1.note.id)

                retrievedRealNote?.id shouldBe postInitRealNoteReplacingStub1.note.id
                retrievedRealNote?.isStub shouldBe false
                retrievedRealNote?.noteNameLowercase shouldBe postInitRealNoteReplacingStub1.note.noteNameLowercase
              }
            }

            describe("WHEN delete post-init stub2 by deleting the leaf note") {
              kernel.workspace().noteMutator.deleteNote(postInitLeaf)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              it("THEN note that replaced post-init stub1 should have no children now") {
                val realNote = noteIdIndex.getByIdOrThrow(postInitRealNoteReplacingStub1.note.id)

                val children = realNote.children()
                children.size shouldBe 0
              }

              it("THEN post-init stub2 should not be in note id index") {
                val retrievedStub2 = noteIdIndex.getById(postInitStub2.id)

                retrievedStub2 shouldBe null
              }

              it("Leaf note should be gone from note id index") {
                val retrievedLeaf = noteIdIndex.getById(postInitLeaf.id)

                retrievedLeaf shouldBe null
              }
            }
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        kernelFactoryMethod =
          thorgKernelForTestsFactory.filteredToNotesThatStartWith(
            FilterNotesStartWith("z-focused-test-case"),
          ),
      ),
  )
