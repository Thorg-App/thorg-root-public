package com.thorg.core.index.searchIndex.impl.queryExecutor

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.index.searchIndex.CommonRetrieveRequest
import com.thorg.core.index.searchIndex.NoteNameLookupRequest
import com.thorg.core.index.searchIndex.SimpleSearchRequest
import com.thorg.core.index.searchIndex.WildcardLookupRequest
import com.thorg.core.index.searchIndex.impl.AnalyzerFactory
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName.UPDATED_MILLIS
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName.VISITED_MILLIS
import com.thorg.core.index.searchIndex.impl.data.QueryWithMetadata
import com.thorg.core.index.searchIndex.impl.query_strategy.FuzzyQueryStrategy
import com.thorg.core.index.searchIndex.impl.query_strategy.PhraseQueryStrategy
import com.thorg.core.index.searchIndex.impl.query_strategy.QueryStrategy
import com.thorg.core.index.searchIndex.impl.query_strategy.WildCardQueryStrategy
import com.thorg.core.orchestration.config.SearchBoostConfig
import org.apache.lucene.index.Term
import org.apache.lucene.search.*

// TODO: extract these extensions in to a separate file

/**
 * Filter by  [CommonRetrieveRequest.inSubtreeNameFilter](thorg://notes/seugcbwy1w89rxypnnhmblg)
 *
 * Matches notes that either:
 * 1. Have exactly the same name as the prefix (exact match)
 * 2. Are within the hierarchy (name starts with prefix + ".")
 * */
private fun BooleanQuery.Builder.addNamePrefixFilterIfExists(request: CommonRetrieveRequest) {
  request.inSubtreeNameFilter?.let { inSubtreeNameFilter ->
    val prefixLowercase = inSubtreeNameFilter.lowercase()

    // Create a boolean query for (exact match OR hierarchy match)
    val prefixQuery = BooleanQuery.Builder()

    // Exact match: note name equals the inSubtreeNameFilter exactly
    prefixQuery.add(
      TermQuery(Term(IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_LOOKUP.fieldName, prefixLowercase)),
      BooleanClause.Occur.SHOULD,
    )

    // Hierarchy match: note name starts with inSubtreeNameFilter + "."
    prefixQuery.add(
      PrefixQuery(Term(IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_LOOKUP.fieldName, "$prefixLowercase.")),
      BooleanClause.Occur.SHOULD,
    )

    // Main Query:
    // ├── [other search conditions]
    // └── FILTER: (exact match OR hierarchy match)  ← This is still a FILTER
    //    ├── SHOULD: exact match with "<inSubtreeNameFilter>"
    //    └── SHOULD: prefix match with "<inSubtreeNameFilter>."
    this.add(
      prefixQuery.build(),
      BooleanClause.Occur.FILTER,
    )
  }
}

private fun BooleanQuery.Builder.addUpdateDateFilterIfExists(request: CommonRetrieveRequest) {
  request.updateDateFilter?.let {
    this.addDateFilter(it, UPDATED_MILLIS)
  }
}

private fun BooleanQuery.Builder.addVisitedDateFilterIfExists(request: CommonRetrieveRequest) {
  request.visitedDateFilter?.let {
    this.addDateFilter(it, VISITED_MILLIS)
  }
}

@AnchorPoint("anchor_point.9IZocAHPgmXeztGxPTRXcwFW")
interface QueryFactory {
  fun buildSearchQuery(simpleSearchRequest: SimpleSearchRequest): QueryWithMetadata

  /** [Secondary Query](thorg://notes/89ipihnou0xz1dwmz38s7js) */
  fun buildSecondarySearchQuery(simpleSearchRequest: SimpleSearchRequest): QueryWithMetadata

  fun buildLookupQuery(lookupRequest: WildcardLookupRequest): QueryWithMetadata

  /**
   * Builds a query for note name-only lookup (for auto-completion).
   * Searches ONLY against [IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_LOOKUP].
   */
  fun buildNoteNameLookupQuery(request: NoteNameLookupRequest): QueryWithMetadata
}

/** QueryFactory specifically for Search requests used by [[QueryFactory]] */
@AnchorPoint("anchor_point.DV2VJ9d7rOvPoq9JIIP2KRjP")
private class SearchQueryBuilder(
  private val searchRequest: SimpleSearchRequest,
  private val analyzerFactory: AnalyzerFactory,
  private val searchBoostConfig: SearchBoostConfig,
) {
  private val queryBuilder = BooleanQuery.Builder()

  companion object {
    private val FIELD_NAMES_THAT_WE_SEARCH_AGAINST =
      listOf(
        // Analyzed fields (component matching)
        IndexDocumentFieldName.CONTENT,
        IndexDocumentFieldName.TITLE,
        IndexDocumentFieldName.TITLE_WITH_ANCESTORS,
        IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_SEARCH,
        IndexDocumentFieldName.VAULT_NAME_LOWERCASE,
        IndexDocumentFieldName.DESCRIPTION,
        IndexDocumentFieldName.NOTE_ID,
        // Exact match fields (compound term matching)
        IndexDocumentFieldName.TITLE_EXACT,
        IndexDocumentFieldName.TITLE_WITH_ANCESTORS_EXACT,
        IndexDocumentFieldName.CONTENT_EXACT,
        IndexDocumentFieldName.DESCRIPTION_EXACT,
      )
  }

  fun build(): QueryWithMetadata =
    buildImpl(
      searchRequest.originalSearchRequest,
      searchRequest.valuesToMatch,
      determineQueryStrategy(),
    )

  fun buildSecondaryQuery(): QueryWithMetadata {
    val valuesToMatch = searchRequest.secondaryQueryWildcardValues

    val queryStrategy = WildCardQueryStrategy()

    return buildImpl(
      searchRequest.originalSearchRequest,
      valuesToMatch,
      queryStrategy,
    )
  }

  private fun buildImpl(
    originalRequest: SimpleSearchRequestUI,
    valuesToMatch: List<String>,
    queryStrategy: QueryStrategy,
  ): QueryWithMetadata {
    var sort: Sort? = null

    /** Support for [Use Empty Query to Get Results Based on Visited Date](thorg://notes/rj326w3c8vw83q88jb6ugps) */
    @AnchorPoint("anchor_point.KwzPKCDQ8TMT3mv45hw2YSok")
    if (originalRequest.searchString.isBlank()) {
      queryBuilder.add(MatchAllDocsQuery(), BooleanClause.Occur.FILTER)

      // Create a Sort object to override the default sort order and instead sort by
      // 'VISITED_MILLIS' in descending order ('true' for descending order) so that
      // the most recently updated notes are returned first when no search string is provided.
      sort = Sort(SortField(VISITED_MILLIS.fieldName, SortField.Type.LONG, true))
    } else {
      valuesToMatch.forEach { valuesToMatchLine ->
        FIELD_NAMES_THAT_WE_SEARCH_AGAINST.forEach { fieldName ->
          addToQueryBuilder(valuesToMatchLine, queryStrategy, fieldName)
        }
      }
    }

    queryBuilder.addNamePrefixFilterIfExists(searchRequest)

    queryBuilder.addUpdateDateFilterIfExists(searchRequest)

    queryBuilder.addVisitedDateFilterIfExists(searchRequest)

    return QueryWithMetadata(queryBuilder.build(), isEmptyOfStringQuery(), sort = sort)
  }

  private fun determineQueryStrategy(): QueryStrategy =
    if (searchRequest.hasPositiveFuzzinessLevel) {
      /** For now if fuzziness is used we don't use phrase query.
       *  Possibly later we can evolve to combine and use some sort of
       *  Fuzzy Phrase Query.  */
      FuzzyQueryStrategy(searchRequest.fuzzinessLevel)
    } else {
      PhraseQueryStrategy(analyzerFactory)
    }

  private fun addToQueryBuilder(
    valuesToMatchLine: String,
    queryStrategy: QueryStrategy,
    fieldName: IndexDocumentFieldName,
  ) {
    val query = getAppropriateQueryForFieldType(queryStrategy, valuesToMatchLine, fieldName)

    queryBuilder.add(
      BoostQuery(
        query,
        searchBoostConfig.getBoostFor(fieldName),
      ),
      BooleanClause.Occur.SHOULD,
    )
  }

  private fun getAppropriateQueryForFieldType(
    queryStrategy: QueryStrategy,
    valuesToMatchLine: String,
    fieldName: IndexDocumentFieldName,
  ): Query {
    if (IndexDocumentFieldName.NOTE_ID == fieldName) {
      // NOTE_ID is special case, and we do not want to apply any fuzziness
      // or wild-carding to it, we want it to be exact match or not a match.
      // As note ids can be pesky by randomly matching with some special values
      // that you search for.
      //
      // We can consider refactoring this later (especially if other special cases come up)
      // for this to happen within queryStrategy domain, however, if its only one special case.
      // keeping it simple for now could be beneficial.
      return TermQuery(Term(fieldName.fieldName, valuesToMatchLine))
    }

    return queryStrategy.buildQuery(valuesToMatchLine, fieldName)
  }

  private fun isEmptyOfStringQuery(): Boolean = searchRequest.isEmptyOfQueryStrings()
}

@AnchorPoint("anchor_point.oS0de19OSSW4I8k8eqyArCDP")
private class LookupQueryBuilder(
  val lookupRequest: WildcardLookupRequest,
) {
  fun build(): QueryWithMetadata {
    val queryBuilder = BooleanQuery.Builder()

    addStringPartOfLookupToQuery(lookupRequest, queryBuilder)

    queryBuilder.addNamePrefixFilterIfExists(lookupRequest)

    queryBuilder.addUpdateDateFilterIfExists(lookupRequest)

    queryBuilder.addVisitedDateFilterIfExists(lookupRequest)

    return QueryWithMetadata(
      queryBuilder.build(),
      shouldKeepZeroScoreDocs = lookupRequest.isEmptyOfQueryStrings(),
    )
  }

  private fun addStringPartOfLookupToQuery(
    lookupRequest: WildcardLookupRequest,
    queryBuilder: BooleanQuery.Builder,
  ) {
    val queryStrategy = WildCardQueryStrategy()

    /**
     * [[tm.doc.internal.file-lookup-query]]
     * thorg://notes/2xbub9o0zy24306c1cs7m5c/
     * */
    lookupRequest.wildLookupStrings.forEach { wildcardQueryString ->
      queryBuilder.add(
        queryStrategy.buildQuery(
          wildcardQueryString,
          IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_LOOKUP,
        ),
        BooleanClause.Occur.MUST,
      )
    }
  }
}

/**
 * Query builder for name-only lookup used by auto-completion.
 * Similar to [LookupQueryBuilder] but uses [NoteNameLookupRequest].
 */
@AnchorPoint("anchor_point.aTpV9XqRK7mNhWzLcYbE8JdF")
private class NoteNameLookupQueryBuilder(
  private val request: NoteNameLookupRequest,
) {
  fun build(): QueryWithMetadata {
    val queryBuilder = BooleanQuery.Builder()

    if (request.lookupString.isNotBlank()) {
      val queryStrategy = WildCardQueryStrategy()
      // Wrap the lookup string with wildcards for partial matching: *query*
      val wildcardPattern = "*${request.lookupString.lowercase()}*"
      queryBuilder.add(
        queryStrategy.buildQuery(
          wildcardPattern,
          IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_LOOKUP,
        ),
        BooleanClause.Occur.MUST,
      )
    }

    queryBuilder.addNamePrefixFilterIfExists(request)
    queryBuilder.addUpdateDateFilterIfExists(request)
    queryBuilder.addVisitedDateFilterIfExists(request)

    return QueryWithMetadata(
      queryBuilder.build(),
      shouldKeepZeroScoreDocs = request.isEmptyOfQueryStrings(),
    )
  }
}

@AnchorPoint("anchor_point.fekfb5dJnNeReCXES78LVlCc")
class QueryFactoryImpl(
  private val analyzerFactory: AnalyzerFactory,
  private val searchBoostConfig: SearchBoostConfig,
) : QueryFactory {
  override fun buildSearchQuery(simpleSearchRequest: SimpleSearchRequest): QueryWithMetadata {
    val effectiveConfig = searchBoostConfig.copyWithOverrides(simpleSearchRequest.searchBoostConfigOverride)
    return SearchQueryBuilder(simpleSearchRequest, analyzerFactory, effectiveConfig).build()
  }

  override fun buildSecondarySearchQuery(simpleSearchRequest: SimpleSearchRequest): QueryWithMetadata {
    val effectiveConfig = searchBoostConfig.copyWithOverrides(simpleSearchRequest.searchBoostConfigOverride)
    return SearchQueryBuilder(simpleSearchRequest, analyzerFactory, effectiveConfig).buildSecondaryQuery()
  }

  override fun buildLookupQuery(lookupRequest: WildcardLookupRequest): QueryWithMetadata = LookupQueryBuilder(lookupRequest).build()

  override fun buildNoteNameLookupQuery(request: NoteNameLookupRequest): QueryWithMetadata =
    NoteNameLookupQueryBuilder(request).build()
}
