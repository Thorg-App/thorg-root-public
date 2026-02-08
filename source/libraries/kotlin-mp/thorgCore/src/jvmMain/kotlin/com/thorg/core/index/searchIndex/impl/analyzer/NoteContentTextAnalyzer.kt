package com.thorg.core.index.searchIndex.impl.analyzer

import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.StopFilter
import org.apache.lucene.analysis.TokenStream
import org.apache.lucene.analysis.core.LowerCaseFilter
import org.apache.lucene.analysis.core.WhitespaceTokenizer
import org.apache.lucene.analysis.en.EnglishAnalyzer
import org.apache.lucene.analysis.miscellaneous.WordDelimiterGraphFilter

/**
 * We aim to use this for markdown note-content, as well as likely will use this
 * for frontmatter metadata like title/description.
 *
 * The main motivation for addition of this versus using the default `StandardAnalyzer`
 * was to allow for searching for note content containing PascalCase.
 * */
class NoteContentTextAnalyzer : Analyzer() {
  override fun createComponents(fieldName: String): TokenStreamComponents {
    // Splits the text into tokens based on whitespace.
    val src = WhitespaceTokenizer()

    var result: TokenStream = wordDelimiterGraphFilter(src)

    // Note: StandardFilter was removed in Lucene 8.0 as it became a no-op.
    // StandardTokenizer now handles normalization internally.

    // LowerCaseFilter normalizes the token text to lowercase,
    // which helps in achieving case-insensitivity in searches.
    result = LowerCaseFilter(result)

    // StopFilter removes stop words from the token stream.
    // Stop words are generally the most common words in a language (like "and", "the", etc.),
    // which do not contribute much to the meaning of a text for searching.
    // Note: Using ENGLISH_STOP_WORDS_SET from EnglishAnalyzer (moved in Lucene 7+)
    result = StopFilter(result, EnglishAnalyzer.ENGLISH_STOP_WORDS_SET)

    return TokenStreamComponents(src, result)
  }

  private fun wordDelimiterGraphFilter(tokenSource: TokenStream): WordDelimiterGraphFilter {
    // - GENERATE_WORD_PARTS: Generates sub-word tokens for words that have internal delimiters.
    //   For example:
    //   - "dash-separated-example" will become "dash", "separated", and "example"
    //   - "underscore_separated_example" will become "underscore", "separated", and "example"
    //   This allows the search functionality to find words more accurately across
    //   different naming conventions.
    val configurationFlag =
      WordDelimiterGraphFilter.GENERATE_WORD_PARTS or

        // - GENERATE_NUMBER_PARTS: Extracts numeric sub-tokens from mixed alphanumeric tokens.
        //   For example:
        //   - "model1234" will become "model" and "1234"
        //   - "temp42value" will be tokenized as "temp", "42", and "value"
        //   This ensures numeric parts are searchable separately, allowing queries to match
        //   numeric values accurately.
        WordDelimiterGraphFilter.GENERATE_NUMBER_PARTS or

        // - SPLIT_ON_CASE_CHANGE: Splits tokens when a change in case is detected
        // (e.g., from lowercase to uppercase).
        //   For example:
        //   - "SuperCoolFeature" will be split into "Super", "Cool", and "Feature"
        //   - "simpleCaseExample" will become "simple", "Case", and "Example"
        //   Splitting tokens at case changes ensures searches for individual words match their parts,
        //   which is crucial for PascalCase or camelCase naming conventions.
        WordDelimiterGraphFilter.SPLIT_ON_CASE_CHANGE or

        // - SPLIT_ON_NUMERICS: Splits tokens where numeric characters are present in alphanumeric tokens.
        //   For example:
        //   - "data123file" will become "data", "123", and "file"
        //   - "number9nine" will be split into "number", "9", and "nine"
        //   This helps isolate numeric sequences from surrounding text, making them easily searchable.
        WordDelimiterGraphFilter.SPLIT_ON_NUMERICS or

        // - STEM_ENGLISH_POSSESSIVE: Removes possessive "'s" suffixes from English words.
        //   For example:
        //   - "dog's" will be transformed to "dog"
        //   - "Jane's book" will become "Jane", "book"
        //   This improves search results by treating possessives as standard terms, reducing
        //   discrepancies in document matching.
        WordDelimiterGraphFilter.STEM_ENGLISH_POSSESSIVE

    return WordDelimiterGraphFilter(
      tokenSource,
      // Flags defining how the WordDelimiterGraphFilter should process tokens.
      configurationFlag,
      // No protected terms provided here (null), meaning all terms will be
      // subject to the splitting rules.
      null,
    )
  }
}
