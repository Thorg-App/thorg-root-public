package com.thorg.core.index.searchIndex.impl

import com.thorg.core.index.searchIndex.impl.analyzer.FileNameAnalyzer
import com.thorg.core.index.searchIndex.impl.analyzer.NoteContentTextAnalyzer
import com.thorg.core.index.searchIndex.impl.analyzer.WhitespaceExactAnalyzer
import com.thorg.core.index.searchIndex.impl.data.AnalyzerType
import com.thorg.core.index.searchIndex.impl.data.Indexable
import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.core.KeywordAnalyzer
import org.apache.lucene.analysis.miscellaneous.PerFieldAnalyzerWrapper
import org.apache.lucene.analysis.standard.StandardAnalyzer

class AnalyzerFactory {
  private constructor()

  companion object {
    // StandardAnalyzer() does not treat "." or "_" as word separators.
    private val fileNameAnalyzer = FileNameAnalyzer()
    private val standardAnalyzer = StandardAnalyzer()
    private val noteContentTextAnalyzer = NoteContentTextAnalyzer()
    private val keywordAnalyzer = KeywordAnalyzer()

    /**
     * WhitespaceExactAnalyzer for exact per-token matching of compound terms.
     * Tokenizes on whitespace and lowercases each token, but does NOT split compound terms.
     */
    private val whitespaceExactAnalyzer = WhitespaceExactAnalyzer()

    /** TODO: re-examine creation of singletons outside of MainApp. */
    private val instance: AnalyzerFactory =
      AnalyzerFactory()

    fun getInstance(): AnalyzerFactory = instance
  }

  fun getAnalyzer(type: AnalyzerType): Analyzer =
    when (type) {
      AnalyzerType.STANDARD -> standardAnalyzer

      AnalyzerType.CONTENT -> noteContentTextAnalyzer

      AnalyzerType.FILE_NAME_FOR_SEARCH -> fileNameAnalyzer

      /**
       * From GPT Chat:
       *
       * KeywordTokenizer used by KeywordAnalyzer in Lucene is designed to output exactly one
       * term, which is the entire input sequence. This means that it won't break up the
       * search terms into individual tokens. This is useful in your case where you want
       * to keep the hierarchical file names intact as single terms, rather than having
       * them broken up into smaller pieces.
       *
       * Using KeywordTokenizer allows you to index and search file names like
       * "test-data.hierarchy.l1-one" as single, unbroken terms. This enables the use of
       * wildcard queries and other advanced search features accurately on the entire string.
       * */
      AnalyzerType.FILE_NAME_FOR_LOOKUP -> keywordAnalyzer

      AnalyzerType.KEYWORD -> keywordAnalyzer

      /**
       * WhitespaceExactAnalyzer for exact per-token matching of compound terms.
       * Used by TITLE_EXACT, CONTENT_EXACT, and DESCRIPTION_EXACT fields.
       *
       * SingleJvm -> "singlejvm" (NOT [single, jvm)
       */
      AnalyzerType.WHITESPACE_EXACT -> whitespaceExactAnalyzer
    }

  /** Creates an analyzer that uses per field analyzer types where applicable, and
   *  has standard analyzer fallback. */
  fun getAnalyzer(indexables: Array<Indexable>): Analyzer {
    val fieldAnalyzers = indexables.associate { it.fieldName to getAnalyzer(it.analyzerType) }

    return PerFieldAnalyzerWrapper(
      standardAnalyzer,
      fieldAnalyzers,
    )
  }
}
