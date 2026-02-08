package com.thorg.core.index.searchIndex.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.kernel.logic.noteCreation.IsNoteEligibleForCreationLogic
import com.thorg.testsetup.NoteMocker
import com.thorg.testsetup.mocks.FakeNoteNameIndex
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain

class NewNoteInSearchEligibilityCheckerTest :
  AsgardDescribeSpec({

    describe("checkEligibility") {

      describe("GIVEN note name already exists in index") {
        val existingNoteName = "existing-note"
        val fakeIndex = fakeIndexWithExistingNames(existingNoteName)
        val eligibilityLogic = IsNoteEligibleForCreationLogic(fakeIndex)
        val checker = NewNoteInSearchEligibilityChecker(eligibilityLogic)
        val request = createSimpleSearchRequest(existingNoteName)

        it("WHEN checkEligibility called THEN isEligibleForNewNote is false") {
          val result = checker.checkEligibility(request)

          result.isEligibleForNewNote shouldBe false
        }

        it("WHEN checkEligibility called THEN reasonWhyNotEligible contains note name") {
          val result = checker.checkEligibility(request)

          result.reasonWhyNotEligible shouldNotBe null
          result.reasonWhyNotEligible shouldContain existingNoteName
        }

        it("WHEN checkEligibility called THEN noteNameForCreation is the search string") {
          val result = checker.checkEligibility(request)

          result.noteNameForCreation shouldBe existingNoteName
        }
      }

      describe("GIVEN existing note matched by search with spaces") {
        val fakeIndex = fakeIndexWithExistingNames("my-note")
        val eligibilityLogic = IsNoteEligibleForCreationLogic(fakeIndex)
        val checker = NewNoteInSearchEligibilityChecker(eligibilityLogic)
        val request = createSimpleSearchRequest("my note")

        it("WHEN checkEligibility called THEN isEligibleForNewNote is false") {
          val result = checker.checkEligibility(request)

          result.isEligibleForNewNote shouldBe false
        }

        it("WHEN checkEligibility called THEN noteNameForCreation uses dashes") {
          val result = checker.checkEligibility(request)

          result.noteNameForCreation shouldBe "my-note"
        }
      }

      describe("GIVEN existing note with different casing") {
        val fakeIndex = fakeIndexWithExistingNames("existing-note")
        val eligibilityLogic = IsNoteEligibleForCreationLogic(fakeIndex)
        val checker = NewNoteInSearchEligibilityChecker(eligibilityLogic)
        val request = createSimpleSearchRequest("EXISTING-NOTE")

        it("WHEN checkEligibility called with same name different case THEN isEligibleForNewNote is false") {
          val result = checker.checkEligibility(request)

          result.isEligibleForNewNote shouldBe false
        }
      }

      describe("GIVEN note name does not exist") {
        // Shared setup: empty index means note does not exist
        val emptyFakeIndex = fakeIndexWithExistingNames()
        val eligibilityLogic = IsNoteEligibleForCreationLogic(emptyFakeIndex)
        val checker = NewNoteInSearchEligibilityChecker(eligibilityLogic)

        describe("AND name is file-friendly") {
          val validName = "new-valid-note"
          val request = createSimpleSearchRequest(validName)

          it("WHEN checkEligibility called THEN isEligibleForNewNote is true") {
            val result = checker.checkEligibility(request)

            result.isEligibleForNewNote shouldBe true
          }

          it("WHEN checkEligibility called THEN reasonWhyNotEligible is null") {
            val result = checker.checkEligibility(request)

            result.reasonWhyNotEligible shouldBe null
          }

          it("WHEN checkEligibility called THEN noteNameForCreation is the search string") {
            val result = checker.checkEligibility(request)

            result.noteNameForCreation shouldBe validName
          }
        }

        describe("AND name contains forbidden character") {
          listOf(
            "note:with:colons" to ':',
            "note/with/slashes" to '/',
            "note<with>angle>brackets" to '<',
            "note|with|pipes" to '|',
          ).forEach { (invalidName, forbiddenChar) ->
            it("WHEN checkEligibility called with [$forbiddenChar] THEN isEligibleForNewNote is false") {
              val request = createSimpleSearchRequest(invalidName)

              val result = checker.checkEligibility(request)

              result.isEligibleForNewNote shouldBe false
            }

            it("WHEN checkEligibility called with [$forbiddenChar] THEN reasonWhyNotEligible is not null") {
              val request = createSimpleSearchRequest(invalidName)

              val result = checker.checkEligibility(request)

              result.reasonWhyNotEligible shouldNotBe null
            }
          }
        }

        describe("AND name contains control character") {
          it("WHEN checkEligibility called with tab THEN isEligibleForNewNote is false") {
            val request = createSimpleSearchRequest("note\twith\ttab")

            val result = checker.checkEligibility(request)

            result.isEligibleForNewNote shouldBe false
          }

          it("WHEN checkEligibility called with newline THEN isEligibleForNewNote is false") {
            val request = createSimpleSearchRequest("note\nwith\nnewline")

            val result = checker.checkEligibility(request)

            result.isEligibleForNewNote shouldBe false
          }
        }

        describe("AND name ends with period") {
          it("WHEN checkEligibility called THEN isEligibleForNewNote is false") {
            val request = createSimpleSearchRequest("note-ending-with-period.")

            val result = checker.checkEligibility(request)

            result.isEligibleForNewNote shouldBe false
          }
        }

        describe("AND name ends with space") {
          it("WHEN checkEligibility called THEN isEligibleForNewNote is true (trailing space is trimmed)") {
            val request = createSimpleSearchRequest("note-ending-with-space ")

            val result = checker.checkEligibility(request)

            result.isEligibleForNewNote shouldBe true
          }

          it("WHEN checkEligibility called THEN noteNameForCreation has trailing space trimmed") {
            val request = createSimpleSearchRequest("note-ending-with-space ")

            val result = checker.checkEligibility(request)

            result.noteNameForCreation shouldBe "note-ending-with-space"
          }
        }

        describe("AND name is empty") {
          it("WHEN checkEligibility called THEN isEligibleForNewNote is false") {
            val request = createSimpleSearchRequest("")

            val result = checker.checkEligibility(request)

            result.isEligibleForNewNote shouldBe false
          }
        }

        describe("AND search string contains spaces") {
          val searchWithSpaces = "hi world there"
          val request = createSimpleSearchRequest(searchWithSpaces)

          it("WHEN checkEligibility called THEN noteNameForCreation uses dashes") {
            val result = checker.checkEligibility(request)

            result.noteNameForCreation shouldBe "hi-world-there"
          }

          it("WHEN checkEligibility called THEN isEligibleForNewNote is true") {
            val result = checker.checkEligibility(request)

            result.isEligibleForNewNote shouldBe true
          }
        }

        describe("AND name is whitespace only") {
          it("WHEN checkEligibility called THEN isEligibleForNewNote is false") {
            val request = createSimpleSearchRequest("   ")

            val result = checker.checkEligibility(request)

            result.isEligibleForNewNote shouldBe false
          }
        }
      }
    }
  })

private fun createSimpleSearchRequest(searchString: String): SimpleSearchRequestImpl =
  SimpleSearchRequestImpl(
    valuesToMatch = listOf(searchString),
    secondaryQueryWildcardValues = emptyList(),
    fuzzinessLevel = 0,
    maxResultCount = null,
    updateDateFilter = null,
    visitedDateFilter = null,
    visitedDateSortThreshold = null,
    originalSearchRequest = SimpleSearchRequestUI(searchString = searchString),
    inSubtreeNameFilter = null,
  )

/**
 * Creates a [FakeNoteNameIndex] that returns a mock note for names
 * in [existingNoteNames] (case-insensitive), empty list otherwise.
 */
private fun fakeIndexWithExistingNames(vararg existingNoteNames: String): FakeNoteNameIndex {
  val namesLowercase = existingNoteNames.map { it.lowercase() }.toSet()
  return FakeNoteNameIndex { noteNameLowercase ->
    if (noteNameLowercase in namesLowercase) {
      listOf(NoteMocker.mockNoteWithName(noteNameLowercase))
    } else {
      emptyList()
    }
  }
}
