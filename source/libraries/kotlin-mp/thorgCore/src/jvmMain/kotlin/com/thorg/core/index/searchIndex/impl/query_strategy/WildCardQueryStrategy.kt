package com.thorg.core.index.searchIndex.impl.query_strategy

import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import org.apache.lucene.index.Term
import org.apache.lucene.search.Query
import org.apache.lucene.search.WildcardQuery

class WildCardQueryStrategy : QueryStrategy {
  override fun buildQuery(
    valuesToMatchLine: String,
    fieldName: IndexDocumentFieldName,
  ): Query = WildcardQuery(Term(fieldName.fieldName, valuesToMatchLine))
}
