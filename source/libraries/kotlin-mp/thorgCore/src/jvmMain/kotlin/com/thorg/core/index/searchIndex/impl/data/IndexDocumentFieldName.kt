package com.thorg.core.index.searchIndex.impl.data

import com.asgard.core.annotation.AnchorPoint

/** @fieldName field name used by the index. */
@AnchorPoint("anchor_point.EJMmTPjCzeaUatgmS3gmN5nU.E")
enum class IndexDocumentFieldName(
  override val fieldName: String,
  override val analyzerType: AnalyzerType,
) : Indexable {
  NOTE_ID("note_id", AnalyzerType.KEYWORD),

  /**
   * For title boost configuration relevant test cases: [[com.thorg.core.testing.TestCase.SEARCH_HOATZIN]]
   *
   * In [[com.thorg.core.testing.TestCase.SEARCH_HOATZIN]] test cases when without adding file name search
   * 1.5 was the first boost that allowed the note with title to show up first.
   *
   * We want file name to have higher boost than content, but not too high to
   * overpower phrase matching.
   * */
  TITLE("title", AnalyzerType.CONTENT),

  /**
   * Exact match field for title - enables case-insensitive exact matching of compound terms.
   * Uses WhitespaceExactAnalyzer to tokenize on whitespace without splitting compound terms.
   * Example: searching "jvminline" finds "JvmInline" in title "Understanding JvmInline annotation".
   *
   * 🔄: Re-evaluate the following: as we likely want to have a higher boost then such
   *     low boost that was assigned by claude to keep tests functioning.
   *     [Make Search Boosts Configurable](thorg://notes/t5rugufv0s7wwgd4o7keof0)
   *
   * Boost value rationale: 0.01f is deliberately very low to act as a tie-breaker only.
   * This preserves the existing ranking hierarchy where filename matches (boost=1.6)
   * take precedence over content matches (boost=1.0). The exact field provides a minimal
   * scoring bump for exact compound term matches without disrupting field precedence.
   */
  @AnchorPoint("anchor_point.JoAiuZAtqEvt1m1ZYqsfyaNN.E")
  TITLE_EXACT("title_exact", AnalyzerType.WHITESPACE_EXACT),

  /**
   * Concatenated ancestor titles with `/` separator.
   * Format: "GrandparentTitle/ParentTitle/NoteTitle"
   * Enables searching notes by any ancestor's title.
   */
  TITLE_WITH_ANCESTORS("title_with_ancestors", AnalyzerType.CONTENT),

  /**
   * Exact match field for ancestor title path.
   * Splits on whitespace and `/` but preserves compound terms within path segments,
   * enabling searches like "jvminline sub-item" to find paths containing "JvmInline/sub-item".
   */
  TITLE_WITH_ANCESTORS_EXACT("title_with_ancestors_exact", AnalyzerType.WHITESPACE_EXACT),

  CONTENT("content", AnalyzerType.CONTENT),

  /**
   * Exact match field for content - enables case-insensitive exact matching of compound terms.
   * Uses WhitespaceExactAnalyzer to tokenize on whitespace without splitting compound terms.
   *
   * Boost value rationale: 0.01f is deliberately very low to act as a tie-breaker only.
   * This preserves the existing ranking hierarchy where filename matches (boost=1.6)
   * take precedence over content matches (boost=1.0). The exact field provides a minimal
   * scoring bump for exact compound term matches without disrupting field precedence.
   */
  @AnchorPoint("anchor_point.qJewvxZXeCt5IiOl3adnYxhT.E")
  CONTENT_EXACT("content_exact", AnalyzerType.WHITESPACE_EXACT),

  NOTE_NAME_LOWERCASE_FOR_SEARCH(
    fieldName = "note_name_lowercase_for_search",
    /** We want a different analyzer for file name as StandardAnalyzer does not
     * split on underscores (_) */
    analyzerType = AnalyzerType.FILE_NAME_FOR_SEARCH,
  ),
  NOTE_NAME_LOWERCASE_FOR_LOOKUP(
    fieldName = "note_name_lowercase_for_lookup",
    analyzerType = AnalyzerType.FILE_NAME_FOR_LOOKUP,
  ),
  VAULT_NAME_LOWERCASE(
    fieldName = "vault_name_lowercase",
    analyzerType = AnalyzerType.FILE_NAME_FOR_SEARCH,
  ),
  DESCRIPTION("description", AnalyzerType.CONTENT),

  /**
   * Exact match field for description - enables case-insensitive exact matching of compound terms.
   * Uses WhitespaceExactAnalyzer to tokenize on whitespace without splitting compound terms.
   *
   * Boost value rationale: 0.01f is deliberately very low to act as a tie-breaker only.
   * This preserves the existing ranking hierarchy where filename matches (boost=1.6)
   * take precedence over content matches (boost=1.0). The exact field provides a minimal
   * scoring bump for exact compound term matches without disrupting field precedence.
   */
  @AnchorPoint("anchor_point.igyv4grGdoyyJGla2Qjvxiwj.E")
  DESCRIPTION_EXACT("description_exact", AnalyzerType.WHITESPACE_EXACT),

  // TODO: We should not be using an analyzer for these fields, but previous code
  // was adding a default value to of StandardAnalyzer. Worth revisiting and making
  // sure these fields can work without an analyzer.
  UPDATED_MILLIS("updated_millis", AnalyzerType.STANDARD),

  /**
   * To power filtering and searches based on last visitation history event
   *
   *  For more info refer to:
   *  - [Visit History (external doc)](thorg://notes/8ibs0piy6rnlh33tewcgoby)
   *  - [Visit History (internal doc)](thorg://notes/y80gzatydfjdz3ze53ybt76) */
  VISITED_MILLIS("visited_millis", AnalyzerType.STANDARD),

  /** OS filesystem last modified time.
   *
   *  Used for incremental re-indexing to detect file changes
   *  via termsEnum approach. Indexed as NumericDocValuesField only
   *  (no LongPoint needed - only value lookup, no range queries). */
  OS_UPDATED_MILLIS("os_updated_millis", AnalyzerType.STANDARD),
}
