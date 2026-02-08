package com.thorg.core.index.searchIndex.impl.analyzer

import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.core.LowerCaseFilter
import org.apache.lucene.analysis.pattern.SimplePatternSplitTokenizer

/**
 * FileNameAnalyzer is a custom text analyzer specifically tailored for processing filenames.
 * It inherits from Lucene's Analyzer class.
 *
 * The goal of this analyzer is to prepare text for indexing by converting text to lowercase
 * and tokenizing it based on certain characters such as dots, dashes, and spaces, among others.
 *
 * The motivation is that StandardAnalyzer did not split on underscores '_'.
 */
class FileNameAnalyzer(
  private val tokenSplitPattern: String = "[.\\-_ ,:;!?]",
) : Analyzer() {
  /**
   * The `createComponents` method is overridden from the Lucene Analyzer class.
   * It's responsible for building the pipeline of token streams to be used
   * for text analysis.
   *
   * @param fieldName The name of the field the text is associated with (Not used in this implementation).
   * @return TokenStreamComponents object that holds both the original source and the processed result.
   */
  override fun createComponents(fieldName: String): TokenStreamComponents {
    // Create a SimplePatternSplitTokenizer that tokenizes an incoming token stream
    // based on a regex pattern.
    //
    // The pattern specifies the characters at which the text should be tokenized.
    val source = SimplePatternSplitTokenizer(tokenSplitPattern)

    // Add a LowerCaseFilter to the token stream pipeline. This converts tokens to lowercase.
    val result = LowerCaseFilter(source)

    // Create and return a TokenStreamComponents object.
    // It holds the original source and the final token stream.
    return TokenStreamComponents(source, result)
  }
}
