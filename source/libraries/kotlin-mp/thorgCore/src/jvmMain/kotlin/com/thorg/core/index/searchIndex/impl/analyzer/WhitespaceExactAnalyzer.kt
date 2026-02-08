package com.thorg.core.index.searchIndex.impl.analyzer

import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.core.LowerCaseFilter
import org.apache.lucene.analysis.core.WhitespaceTokenizer

/**
 * Analyzer for exact per-token matching of compound terms.
 *
 * This analyzer tokenizes on whitespace and lowercases each token, but does NOT
 * apply WordDelimiterGraphFilter or other analysis that would split compound terms.
 *
 * Example:
 * - Input: "Understanding JvmInline annotation"
 * - Tokens: ["understanding", "jvminline", "annotation"]
 *
 * This allows searching for "jvminline" to match the second token exactly, while
 * the analyzed TITLE field provides component matching ("inline" finds "JvmInline").
 *
 * Behavior Comparison:
 * ```
 * Input: "Understanding JvmInline annotation"
 *
 * NoteContentTextAnalyzer (analyzed field):
 * - Tokens: ["understanding", "jvm", "inline", "annotation"]
 * - Search "inline" → MATCH ✅
 * - Search "jvminline" → NO MATCH ❌
 *
 * WhitespaceExactAnalyzer (exact field):
 * - Tokens: ["understanding", "jvminline", "annotation"]
 * - Search "inline" → NO MATCH ❌
 * - Search "jvminline" → MATCH ✅
 * ```
 */
class WhitespaceExactAnalyzer : Analyzer() {
  override fun createComponents(fieldName: String): TokenStreamComponents {
    val tokenizer = WhitespaceTokenizer()
    val filter = LowerCaseFilter(tokenizer)
    return TokenStreamComponents(tokenizer, filter)
  }
}
