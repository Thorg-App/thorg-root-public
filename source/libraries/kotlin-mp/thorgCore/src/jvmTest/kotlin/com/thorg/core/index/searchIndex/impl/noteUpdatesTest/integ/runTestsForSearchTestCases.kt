@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.integ

import com.testsetup.testdata.PreTestCaseExpectedState
import com.testsetup.testdata.SimpleSearchTestCase
import com.thorg.core.data.*
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.testExtensions.getOneAndOnlyByOriginalName
import com.thorg.testsetup.extensions.assertDoesNotContainNoteWithName
import io.kotest.core.spec.style.scopes.DescribeSpecContainerScope
import kotlin.test.assertEquals

suspend fun verifyPreConditionState(
  preConditionStateCheck: PreTestCaseExpectedState,
  thorgKernel: ThorgKernel,
) {
  preConditionStateCheck.expectedNoteNamesToUpdateDates?.forEach { preConditionNote ->
    val note =
      thorgKernel.workspace().notes().getOneAndOnlyByOriginalName(
        preConditionNote.noteName,
      )

    assertEquals(
      preConditionNote.updatedDate.toEpochMilliseconds(),
      note.updatedMillis(),
      "Pre condition failure update dates are mis-aligned, \npre-condition note update date=${preConditionNote.updatedDate.toEpochMilliseconds()}, \nActual note update date=${note.updatedMillis()}, \nFor note name=${preConditionNote.noteName}",
    )
  }
}

suspend fun DescribeSpecContainerScope.runTestsForSearchTestCases(
  testCases: List<SimpleSearchTestCase>,
  thorgKernel: ThorgKernel,
) {
  testCases.forEach { testCase ->
    testCase.searchRequests.forEach { searchRequest ->
      describe(
        "Search request string='${searchRequest.searchString}' " +
          "fuzzyLevel=${searchRequest.fuzzinessLevel}. Description: ${testCase.description}",
      ) {
        // Function to format the title of the `it` test case
        fun formatItTitle(itSpecificMsg: String): String =
          "[TestCaseDescription: ${testCase.description}]. $itSpecificMsg for search_request=$searchRequest"

        // In describe block we should test the pre-conditions if they exist prior
        // to starting.
        if (testCase.preConditionStateCheck != null) {
          verifyPreConditionState(testCase.preConditionStateCheck, thorgKernel)
        }

        // Run the actual search request.
        val reply = thorgKernel.workspace().searchProcessor().search(searchRequest)

        if (testCase.expectedNoteNames.isNotEmpty()) {
          it(
            formatItTitle("Should have expected note names: ${testCase.expectedNoteNames}"),
          ) {
            reply shouldHaveNoteNames testCase.expectedNoteNames
          }
        }

        if (testCase.orderedNoteNames.isNotEmpty()) {
          it(
            formatItTitle("Should have expected note names in order: ${testCase.orderedNoteNames}"),
          ) {
            reply.shouldHaveNoteNamesInOrder(testCase.orderedNoteNames, thorgKernel)
          }
        }

        if (testCase.expectedNoteNameSize != null) {
          it(
            formatItTitle("Should have expected note name size: ${testCase.expectedNoteNameSize}"),
          ) {
            reply shouldHaveSize testCase.expectedNoteNameSize
          }
        }

        if (testCase.nonExpectedNoteNames.isNotEmpty()) {
          it(
            formatItTitle("Should not have non expected note names: ${testCase.nonExpectedNoteNames}"),
          ) {
            testCase.nonExpectedNoteNames.forEach { nonExpectedNoteName ->
              reply.noteBundle.assertDoesNotContainNoteWithName(nonExpectedNoteName)
            }
          }
        }

        if (testCase.expectedTopResultNoteName != null) {
          it(
            formatItTitle("Should have expected top result note name: ${testCase.expectedTopResultNoteName}"),
          ) {
            reply shouldHaveTopNoteName testCase.expectedTopResultNoteName
          }
        }
      }
    }
  }
}
