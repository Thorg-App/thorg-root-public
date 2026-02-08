package com.thorg.core.index.searchIndex.impl.query_strategy

import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import org.apache.lucene.index.Term
import org.apache.lucene.search.FuzzyQuery
import org.apache.lucene.search.Query

class FuzzyQueryStrategy(
  private val fuzzinessLevel: Int,
) : QueryStrategy {
  override fun buildQuery(
    valuesToMatchLine: String,
    fieldName: IndexDocumentFieldName,
  ): Query = FuzzyQuery(Term(fieldName.fieldName, valuesToMatchLine), fuzzinessLevel)
}
