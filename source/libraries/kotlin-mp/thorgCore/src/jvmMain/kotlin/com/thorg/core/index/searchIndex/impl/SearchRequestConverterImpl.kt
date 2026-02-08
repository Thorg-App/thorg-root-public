package com.thorg.core.index.searchIndex.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.data.request.LookupRequestUI
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.index.searchIndex.SearchRequestConverter
import com.thorg.core.index.searchIndex.SimpleSearchRequest
import com.thorg.core.index.searchIndex.WildcardLookupRequest
import com.thorg.core.serialization.JsonUtil

class SearchRequestConverterImpl(
  private val outFactory: OutFactory,
) : SearchRequestConverter {
  private val out: Out = outFactory.getOutForClass(SearchRequestConverterImpl::class)

  override suspend fun convertLookupRequestIgnoreCase(lookupRequest: LookupRequestUI): WildcardLookupRequest {
    val massaged =
      lookupRequest.lookupString
        .split(" ")
        .filter { it.isNotBlank() }
        .map { WildcardMassager.massageLookupString(it) }

    val wildcardLookupRequest =
      WildcardLookupRequest(
        originalLookupRequest = lookupRequest,
        wildLookupStrings = massaged,
        maxResultCount = lookupRequest.maxResultCount,
        updateDateFilter = lookupRequest.updateDateFilter,
      )

    out.debug(
      "Converted lookup request to wildcard lookup request",
      values = {
        listOf(Val(JsonUtil.toJson(WildcardLookupRequest.serializer(), wildcardLookupRequest), ValType.JSON_USER_SPECIFIC))
      },
    )

    return wildcardLookupRequest
  }

  override fun convertToSimpleSearchRequest(searchRequest: SimpleSearchRequestUI): SimpleSearchRequest {
    val valuesToMatch = splitBySearchTermRules(searchRequest.searchString)

    return SimpleSearchRequestImpl(
      valuesToMatch = valuesToMatch,
      secondaryQueryWildcardValues = WildcardMassager.massageForSecondarySearchQuery(valuesToMatch),
      fuzzinessLevel = searchRequest.fuzzinessLevel,
      maxResultCount = searchRequest.maxResultCount,
      updateDateFilter = searchRequest.updateDateFilter,
      visitedDateFilter = searchRequest.visitedDateFilter,
      visitedDateSortThreshold = searchRequest.visitedDateSortThreshold,
      inSubtreeNameFilter = searchRequest.inSubtreeNameFilter,
      originalSearchRequest = searchRequest,
      searchBoostConfigOverride = searchRequest.searchBoostConfigOverride,
    )
  }

  /**
   * 1. "" - quoted text: keep the strings together until closing quote.
   * 2. " - opened, non closed quote: keep the strings together until end of entire input.
   * */
  private fun splitBySearchTermRules(inputString: String): MutableList<String> {
    val collector = mutableListOf<String>()
    val currentTerm = StringBuilder()
    var isInsideQuotes = false

    for (char in inputString) {
      when (char) {
        '\"' -> {
          if (isInsideQuotes && currentTerm.isNotEmpty()) {
            // Close quote, add current term to our values
            collector.add(currentTerm.toString())

            currentTerm.clear()
          }
          isInsideQuotes = !isInsideQuotes
        }

        ' ' -> {
          if (isInsideQuotes) {
            // We are inside the quotes hence, every space counts as a character
            currentTerm.append(char)
          } else if (currentTerm.isNotEmpty()) {
            collector.add(currentTerm.toString())
            currentTerm.clear()
          }
          // When we are outside the quotes, and don't have a term we want to ignore spaces.
        }

        else -> {
          currentTerm.append(char)
        }
      }
    }

    // Add remaining term if any
    if (currentTerm.isNotEmpty()) {
      collector.add(currentTerm.toString())
    }

    return collector
  }
}
