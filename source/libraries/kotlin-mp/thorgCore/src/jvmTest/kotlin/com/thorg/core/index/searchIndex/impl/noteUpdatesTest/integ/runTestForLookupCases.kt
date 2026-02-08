package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.integ

import com.testsetup.testdata.LookupTestCase
import com.thorg.core.data.response.LookupReply
import com.thorg.core.kernel.ThorgKernel
import com.thorg.testsetup.extensions.assertDoesNotContainNoteWithName
import com.thorg.testsetup.extensions.getNoteAtIndex
import io.kotest.core.spec.style.scopes.DescribeSpecContainerScope
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

suspend fun DescribeSpecContainerScope.runTestForLookupCases(
  testCases: List<LookupTestCase>,
  thorgKernel: ThorgKernel,
) {
  val searchProcessor = thorgKernel.workspace().searchProcessor()

  testCases.forEach { testCase ->
    testCase.lookupRequest.forEach { lookupRequest ->
      describe("Lookup string=/${lookupRequest.lookupString}/ Description=${testCase.description}. ") {
        fun formatItTitle(itSpecificMsg: String): String =
          "[TestCaseDescription: ${testCase.description}]. $itSpecificMsg for lookup_request=$lookupRequest"

        val result = searchProcessor.lookupIgnoreCase(lookupRequest)
        val resultBundle = result.noteBundle

        if (testCase.expectedNoteNames.isNotEmpty()) {
          it(formatItTitle("should have expected note names: ${testCase.expectedNoteNames}")) {
            testCase.expectedNoteNames.forEach { expectedNoteName ->
              result.assertContainsNoteWithName(expectedNoteName)
            }
          }

          if (testCase.areExpectedNoteNamesOrdered) {
            it(
              formatItTitle(
                "should have expected note names in order, expected: ${testCase.expectedNoteNames}",
              ),
            ) {
              testCase.expectedNoteNames.forEachIndexed { index, expectedNoteName ->
                resultBundle
                  .getNoteAtIndex(index)
                  .noteNameLowercase shouldBe expectedNoteName.lowercase()
              }
            }
          }
        }

        if (testCase.nonExpectedNoteNames.isNotEmpty()) {
          it(
            formatItTitle(
              "Should NOT have non expected note names, nonExpectedNoteNames=${testCase.nonExpectedNoteNames}",
            ),
          ) {
            testCase.nonExpectedNoteNames.forEach { nonExpectedNoteName ->
              resultBundle.assertDoesNotContainNoteWithName(nonExpectedNoteName)
            }
          }
        }

        /**
         * Refer to [[QueryWithMetadata.shouldKeepZeroScoreDocs]] for more info on
         * when we want to keep zero score docs.
         * */
        if (lookupRequest.lookupString.isNotEmpty()) {
          it(
            formatItTitle(
              "should have match score above 0, " +
                "to make sure we are respecting search strings passed",
            ),
          ) {
            resultBundle.searchResults.forEach {
              it.score.score shouldBeGreaterThan 0.0
            }
          }
        }
      }
    }
  }
}

fun LookupReply.assertContainsNoteWithName(name: String) {
  if (!this.noteBundle.hasNoteWithName(name)) {
    val builder = StringBuilder()
    builder.append("### NoteBundle does not contain note with name=$name\n\n")
    builder.append("There are ${this.noteBundle.searchResults.size} results in bundle\n")
    builder.append("Which include the following notes:\n")
    this.noteBundle.asNotes().forEach {
      builder.append("- ${it.noteNameOriginalCase}\n")
    }
    builder.append("\nBut none of them have the name $name\n")

    throw AssertionError(builder)
  }
}
