package com.thorg.core.index.searchIndex.impl

import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import com.thorg.core.orchestration.config.ThorgConfigManager
import org.apache.lucene.document.*

/** If you modify this you likely want to also modify [[com.thorg.core.index.searchIndex.impl.queryExecutor.QueryFactoryImpl]] */
class IndexDocumentFactory(
  private val thorgConfigManager: ThorgConfigManager,
  private val noteNameIndex: NoteNameIndex,
  outFactory: OutFactory,
) {
  suspend fun buildDocument(note: Note): Document {
    val doc = Document()

    // We will use the note id to look up the note objects matching the search results.
    //
    // Why we are using a StringField instead of TextField for the note ID:
    // [[tm.tools.lucene.update-docs.use-StringField-for-IDs]]/rhm6qx0jrgelsn2tc8cfft9
    doc.add(StringField(IndexDocumentFieldName.NOTE_ID.fieldName, note.id, Field.Store.YES))

    // Analyzed fields (existing - for component matching)
    doc.add(typicalTextField(IndexDocumentFieldName.TITLE, note.title))
    doc.add(typicalTextField(IndexDocumentFieldName.CONTENT, note.markdownContentRaw()))
    doc.add(typicalTextField(IndexDocumentFieldName.DESCRIPTION, note.description))

    // Exact match fields (for compound term matching)
    doc.add(exactMatchField(IndexDocumentFieldName.TITLE_EXACT, note.title))
    doc.add(exactMatchField(IndexDocumentFieldName.CONTENT_EXACT, note.markdownContentRaw()))
    doc.add(exactMatchField(IndexDocumentFieldName.DESCRIPTION_EXACT, note.description))

    // Ancestor titles - enables searching notes by any ancestor's title
    val titleWithAncestors = noteNameIndex.ancestorsAndMe(note)
      .map { it.title }
      .joinToString("/")
    doc.add(typicalTextField(IndexDocumentFieldName.TITLE_WITH_ANCESTORS, titleWithAncestors))
    doc.add(exactMatchField(IndexDocumentFieldName.TITLE_WITH_ANCESTORS_EXACT, titleWithAncestors))

    // We store the note name twice in the index as they have different analyzers.
    //
    // For one of these values we will store the original value in the field to aid debugging.
    doc.add(typicalTextField(IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_SEARCH, note.noteNameLowercase, Field.Store.YES))
    doc.add(StringField(IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_LOOKUP.fieldName, note.noteNameLowercase, Field.Store.NO))

    // Vault name for search - allows filtering results by vault
    doc.add(typicalTextField(IndexDocumentFieldName.VAULT_NAME_LOWERCASE, note.vault.nameLowercase, Field.Store.NO))

    /**
     * ## LongPoint - For range queries: "Find notes updated in the last 7 days"
     *
     * 1. `LongPoint("lastModified", lastModifiedTime)`:
     *    - **Purpose**: This is used for range queries. The `LongPoint` field
     *    type allows you to efficiently perform range searches, such as finding
     *    all documents with a last modified time within a certain range.
     *    - **Storage**: The actual value isn't stored in a human-readable
     *        format, but rather in a way that's optimized for fast searching.
     *    - **Usage**: This is used when you want to filter or search
     *        based on a range of values.
     *
     * LongPoint Note: https://www.glassthought.com/notes/vn9hb0kbmhvox6ptsc3orfg/
     *
     * Given that we aim to grab the note object instance after finding the matches
     * we won't be storing the value as StoredField for now.
     * Stored Point Note: https://www.glassthought.com/notes/fq38fgptntuqil38nlscuyc/
     * */
    val lastVisitedMillis = note.lastVisitedMillis()
    doc.add(LongPoint(IndexDocumentFieldName.VISITED_MILLIS.fieldName, lastVisitedMillis))
    doc.add(LongPoint(IndexDocumentFieldName.UPDATED_MILLIS.fieldName, note.updatedMillis()))

    /**
     * ## For sorting: "Order results by most recently updated"
     *
     * NumericDocValuesField is needed for sorting at the time of the query,
     * Use case when we want to get all the last updated notes.
     * */
    doc.add(NumericDocValuesField(IndexDocumentFieldName.VISITED_MILLIS.fieldName, lastVisitedMillis))
    doc.add(NumericDocValuesField(IndexDocumentFieldName.UPDATED_MILLIS.fieldName, note.updatedMillis()))

    /** OS filesystem modification time for incremental re-indexing.
     *  Only NumericDocValuesField needed (not LongPoint) - we use
     *  termsEnum approach for value lookup, not range queries. */
    doc.add(NumericDocValuesField(IndexDocumentFieldName.OS_UPDATED_MILLIS.fieldName, note.osUpdatedMillis()))

    // TODO: store other needed fields (such as original note name)
    return doc
  }

  private fun typicalTextField(
    fieldName: IndexDocumentFieldName,
    fieldVal: String,
    shouldStoreOriginalTextValue: Field.Store =
      thorgConfigManager
        .indexConfig()
        .documentStorageConfig
        .textFieldShouldStoreOriginalTextValueDefault
        .toFieldStoreEnum(),
  ): TextField = TextField(fieldName.fieldName, fieldVal, shouldStoreOriginalTextValue)

  /**
   * Creates a TextField for exact per-token matching of compound terms.
   *
   * The field will be analyzed by WhitespaceExactAnalyzer which tokenizes on
   * whitespace and lowercases each token, enabling searches like "jvminline"
   * to match the second token in "Understanding JvmInline annotation".
   *
   * As WordSplit type analyzers will end up splitting JvmInline into [jvm, inline]
   * Not allowing users to find 'JvmInline' by searching 'jvminline'
   *
   * @param fieldName The field name from IndexDocumentFieldName enum
   * @param fieldVal The raw field value to be indexed
   * @return TextField that will be analyzed with WhitespaceExactAnalyzer
   */
  private fun exactMatchField(
    fieldName: IndexDocumentFieldName,
    fieldVal: String,
  ): TextField {
    // TextField will be analyzed by WhitespaceExactAnalyzer (tokenizes on whitespace, lowercases each token)
    // Use Field.Store.NO as we don't need to retrieve the value
    return TextField(fieldName.fieldName, fieldVal, Field.Store.NO)
  }
}

private fun Boolean.toFieldStoreEnum(): Field.Store =
  if (this) {
    Field.Store.YES
  } else {
    Field.Store.NO
  }
