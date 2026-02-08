package com.thorg.core.index.searchIndex.impl.data

enum class AnalyzerType {
  STANDARD,
  CONTENT,
  KEYWORD,
  FILE_NAME_FOR_SEARCH,
  FILE_NAME_FOR_LOOKUP,

  /**
   * Whitespace exact analyzer for per-token exact matching of compound terms.
   * Tokenizes on whitespace and lowercases each token, but does NOT split compound terms
   * like WordDelimiterGraphFilter does.
   * Example: "JvmInline annotation" -> ["jvminline", "annotation"]
   */
  WHITESPACE_EXACT,
}
