package com.thorg.core.index.searchIndex.impl.query_strategy

import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import org.apache.lucene.search.Query

interface QueryStrategy {
  fun buildQuery(
    valuesToMatchLine: String,
    fieldName: IndexDocumentFieldName,
  ): Query
}
