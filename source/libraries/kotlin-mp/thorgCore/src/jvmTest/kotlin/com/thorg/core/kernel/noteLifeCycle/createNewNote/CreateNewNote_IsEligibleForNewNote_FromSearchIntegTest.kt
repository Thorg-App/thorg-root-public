package com.thorg.core.kernel.noteLifeCycle.createNewNote

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.request.DateFilter
import com.thorg.core.data.request.SINCE_YESTERDAY
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.kernel.search
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain

/**
 * Integ test as part of
 * [Create new note: As Part of Search](thorg://notes/swzw5eczjh6id0os3ks4wh0)
 * This test checks whether the isEligibleForNewNote flag is set correctly.
 * */
@AnchorPoint("anchor_point.s9mdvqOh6G7ajDOMlUpa3Sfx.E")
@Suppress("ClassName")
@OptIn(ExperimentalKotest::class)
class CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest::class)

      describe(CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("GIVEN kernel with note1") {
          kernel.createNewNote("note1")
          awaitKernelSettled()

          describe("WHEN we search for note1 (existing)") {
            val searchReply = kernel.search(SimpleSearchRequestUI("note1"))

            it("THEN isEligibleForNewNote is false") {
              searchReply.isEligibleForNewNote shouldBe false
            }

            it("THEN noteCreationEligibility.noteNameForCreation is note1") {
              searchReply.noteCreationEligibility.noteNameForCreation shouldBe "note1"
            }

            it("THEN noteCreationEligibility.reasonWhyNotEligible contains note1") {
              searchReply.noteCreationEligibility.reasonWhyNotEligible shouldNotBe null
              searchReply.noteCreationEligibility.reasonWhyNotEligible shouldContain "note1"
              searchReply.noteCreationEligibility.reasonWhyNotEligible shouldContain "already exists"
            }
          }

          describe("WHEN we search for note2 (non-existent)") {
            val searchReply = kernel.search(SimpleSearchRequestUI("note2"))

            it("THEN isEligibleForNewNote is true") {
              searchReply.isEligibleForNewNote shouldBe true
            }

            it("THEN noteCreationEligibility.noteNameForCreation is note2") {
              searchReply.noteCreationEligibility.noteNameForCreation shouldBe "note2"
            }

            it("THEN noteCreationEligibility.reasonWhyNotEligible is null") {
              searchReply.noteCreationEligibility.reasonWhyNotEligible shouldBe null
            }
          }

          it("WHEN we search for note2 (non existent) and we filtered by visit date THEN isEligibleForNewNote=true") {
            kernel
              .search(
                SimpleSearchRequestUI(
                  searchString = "note2",
                  visitedDateFilter = DateFilter.SINCE_YESTERDAY,
                ),
              ).isEligibleForNewNote shouldBe true
          }

          it("WHEN we search for note2 (non existent) BUT we filtered by update date THEN isEligibleForNewNote=true") {

            kernel
              .search(
                SimpleSearchRequestUI(
                  searchString = "note2",
                  updateDateFilter = DateFilter.SINCE_YESTERDAY,
                ),
              ).isEligibleForNewNote shouldBe true
          }

          describe("WHEN we search for 'my note' with spaces (and note 'my-note' exists)") {
            kernel.createNewNote("my-note")
            awaitKernelSettled()
            val searchReply = kernel.search(SimpleSearchRequestUI("my note"))

            it("THEN isEligibleForNewNote is false (spaces converted to dashes match existing note)") {
              searchReply.isEligibleForNewNote shouldBe false
            }

            it("THEN noteCreationEligibility.noteNameForCreation is my-note") {
              searchReply.noteCreationEligibility.noteNameForCreation shouldBe "my-note"
            }
          }

          describe("WHEN we search for 'new note' with spaces (non-existent)") {
            val searchReply = kernel.search(SimpleSearchRequestUI("new note"))

            it("THEN isEligibleForNewNote is true") {
              searchReply.isEligibleForNewNote shouldBe true
            }

            it("THEN noteCreationEligibility.noteNameForCreation is new-note") {
              searchReply.noteCreationEligibility.noteNameForCreation shouldBe "new-note"
            }
          }

          describe("WHEN we search for note:with:colons (invalid file name)") {
            val searchReply = kernel.search(SimpleSearchRequestUI("note:with:colons"))

            it("THEN isEligibleForNewNote is false") {
              searchReply.isEligibleForNewNote shouldBe false
            }

            it("THEN noteCreationEligibility.reasonWhyNotEligible indicates invalid file name") {
              searchReply.noteCreationEligibility.reasonWhyNotEligible shouldNotBe null
              searchReply.noteCreationEligibility.reasonWhyNotEligible shouldContain "not a valid file name"
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
