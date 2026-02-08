package com.thorg.core.index.searchIndex.impl.data

interface Indexable {
  val fieldName: String
  val analyzerType: AnalyzerType
}
