package com.thorg.core.index.searchIndex.impl.query_strategy

import com.thorg.core.index.searchIndex.impl.AnalyzerFactory
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute
import org.apache.lucene.analysis.tokenattributes.PositionIncrementAttribute
import org.apache.lucene.index.Term
import org.apache.lucene.search.PhraseQuery
import org.apache.lucene.search.Query

/**
 * Constructs a `PhraseQuery` that targets exact matches for the provided content line.
 *
 * [PhraseQuery Doc](https://lucene.apache.org/core/7_3_0/core/org/apache/lucene/search/PhraseQuery.html)
 *
 * A phrase query allows the engine to look for entities that exactly match the given phrase,
 * rather than entities that match individual tokens from the phrase. This function is useful
 * when users search for exact phrases, as indicated by enclosing the search string in quotes.
 *
 * @param analyzer The text analyzer used for tokenization.
 * @param valuesToMatchLine The content line to create a phrase query for.
 * @param fieldName The field name to target.
 *
 * @return The constructed `PhraseQuery` targeting exact matches for the content line.
 */
class PhraseQueryStrategy(
  private val analyzerFactory: AnalyzerFactory,
) : QueryStrategy {
  override fun buildQuery(
    valuesToMatchLine: String,
    fieldName: IndexDocumentFieldName,
  ): Query {
    val builder = PhraseQuery.Builder()
    val analyzer = analyzerFactory.getAnalyzer(fieldName.analyzerType)

    // The analyzer tokenizes the given content. The first argument is `fieldName`
    // which we've set to null. We don't need to specify a field name since we're
    // only concerned with tokenizing the content and extracting attributes from
    // the token stream, not associating tokens with specific fields.
    analyzer
      .tokenStream(fieldName.fieldName, valuesToMatchLine)
      .use { tokenStream ->
        // Retrieve the CharTermAttribute from the token stream, which represents the text
        // of the current token. If the attribute was not present, it will be added to the stream.
        //
        // Every time tokenStream.incrementToken() is called, this attribute will
        // provide the text of the current token.
        val charTermAttr = tokenStream.addAttribute(CharTermAttribute::class.java)

        // Extract positional increment attributes from tokens. This is used
        // to handle position increments in multi-token synonyms or when tokens
        // are removed such as stop words.
        val posIncrAttr = tokenStream.addAttribute(PositionIncrementAttribute::class.java)

        // Reset the token stream to ensure it's in the correct state.
        tokenStream.reset()
        var position = 0

        // Iterate through each token in the stream.
        while (tokenStream.incrementToken()) {
          // Update our position by adding the position increment.
          // This helps in preserving the original sequence of words in the content.
          position += posIncrAttr.positionIncrement

          // Add the token to our PhraseQuery builder with its corresponding position.
          builder.add(Term(fieldName.fieldName, charTermAttr.toString()), position)
        }

        // Indicate the end of processing the token stream.
        tokenStream.end()
      }

    return builder.build()
  }
}
