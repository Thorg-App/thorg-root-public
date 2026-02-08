# Lucene Index Reading Benchmark Findings

## Benchmark Results (2001 notes, 20 iterations)

| Use Case | Document Iteration | TermsEnum | Speedup |
|----------|-------------------|-----------|---------|
| Note IDs only | 5.557 ms | 0.958 ms | **5.8x** |
| Note IDs + Timestamp | 5.351 ms | 1.425 ms | **3.8x** |

## Recommended Approach: TermsEnum

Use `LuceneIndexNoteIdReader_TermsEnum` for reading all note IDs from the index.

### Why TermsEnum is Faster

- **Document Iteration**: Opens storedFields, iterates all docs, loads field per doc
- **TermsEnum**: Iterates term dictionary directly - terms are already sorted and indexed

## Required Field Indexing for TermsEnum Approach

### For `note_id` (String field) - Already Correct

```kotlin
// StringField with Store.YES enables both:
// - TermsEnum iteration (indexed as single token)
// - StoredFields retrieval if needed
doc.add(StringField("note_id", noteId, Field.Store.YES))
```

### For `os_updated_millis` (New numeric field)

To read timestamps via TermsEnum approach, add **NumericDocValuesField**:

```kotlin
// In IndexDocumentFactory.buildDocument():
doc.add(NumericDocValuesField(IndexDocumentFieldName.OS_UPDATED_MILLIS.fieldName, note.osUpdatedMillis))
```

**NumericDocValuesField** enables:
- Fast per-document numeric value lookup via `NumericDocValues.get(docId)`
- Efficient iteration without loading stored fields
- Sorting capability at query time

### Optional: Add LongPoint for Range Queries

If you need to query "notes updated in last 7 days":

```kotlin
doc.add(LongPoint(IndexDocumentFieldName.OS_UPDATED_MILLIS.fieldName, note.osUpdatedMillis))
```

## Summary: Adding `os_updated_millis`

1. Add enum value to `IndexDocumentFieldName`:
   ```kotlin
   OS_UPDATED_MILLIS("os_updated_millis", AnalyzerType.KEYWORD),
   ```

2. Add field in `IndexDocumentFactory.buildDocument()`:
   ```kotlin
   doc.add(NumericDocValuesField(IndexDocumentFieldName.OS_UPDATED_MILLIS.fieldName, note.osUpdatedMillis))
   // Optional: for range queries
   doc.add(LongPoint(IndexDocumentFieldName.OS_UPDATED_MILLIS.fieldName, note.osUpdatedMillis))
   ```

3. Use `LuceneIndexNoteIdReader_TermsEnum.readAllNoteMetadata()` pattern to read values.
