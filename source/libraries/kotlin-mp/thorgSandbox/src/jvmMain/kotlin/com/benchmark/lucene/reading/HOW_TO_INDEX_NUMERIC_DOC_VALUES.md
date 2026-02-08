# How to Index and Read NumericDocValuesField

## What is NumericDocValuesField?

DocValues are column-oriented storage for per-document numeric values. Unlike stored fields (row-oriented), DocValues are optimized for:
- Fast per-document value lookup by docId
- Sorting at query time
- Iterating all values efficiently

## Indexing

### In IndexDocumentFactory.kt

```kotlin
import org.apache.lucene.document.NumericDocValuesField

// In buildDocument():
doc.add(NumericDocValuesField("field_name", longValue))
```

### Current Example (from IndexDocumentFactory.kt)

```kotlin
doc.add(NumericDocValuesField(IndexDocumentFieldName.VISITED_MILLIS.fieldName, lastVisitedMillis))
doc.add(NumericDocValuesField(IndexDocumentFieldName.UPDATED_MILLIS.fieldName, note.updatedMillis))
```

## Reading

### Get NumericDocValues from LeafReader

```kotlin
import org.apache.lucene.index.DirectoryReader
import org.apache.lucene.index.NumericDocValues
import org.apache.lucene.store.FSDirectory

val directory = FSDirectory.open(indexDir.toPath())
val reader = DirectoryReader.open(directory)

for (leafReaderContext in reader.leaves()) {
    val leafReader = leafReaderContext.reader()

    // Get the DocValues for a specific field
    val docValues: NumericDocValues? = leafReader.getNumericDocValues("field_name")

    if (docValues != null) {
        // Iterate through documents
        for (docId in 0 until leafReader.maxDoc()) {
            // Must advance to the document first
            if (docValues.advanceExact(docId)) {
                val value: Long = docValues.longValue()
                // use value...
            }
        }
    }
}
```

### Key Methods

| Method | Description |
|--------|-------------|
| `leafReader.getNumericDocValues(field)` | Get DocValues accessor for field |
| `docValues.advanceExact(docId)` | Position at specific doc, returns false if no value |
| `docValues.longValue()` | Get the value (call after advanceExact) |

## Complete Example: Read Note IDs + Timestamps

```kotlin
fun readAllNoteMetadata(indexDir: DirectoryLuceneIndex): List<IndexedNoteMetadata> {
    val result = mutableListOf<IndexedNoteMetadata>()

    FSDirectory.open(indexDir.toPath()).use { directory ->
        DirectoryReader.open(directory).use { reader ->
            for (leafReaderContext in reader.leaves()) {
                val leafReader = leafReaderContext.reader()
                val storedFields = leafReader.storedFields()
                val updatedMillisDocValues = leafReader.getNumericDocValues("updated_millis")

                for (docId in 0 until leafReader.maxDoc()) {
                    // Get note_id from stored field
                    val doc = storedFields.document(docId, setOf("note_id"))
                    val noteId = doc.get("note_id") ?: continue

                    // Get timestamp from DocValues
                    val updatedMillis = if (updatedMillisDocValues?.advanceExact(docId) == true) {
                        updatedMillisDocValues.longValue()
                    } else {
                        0L
                    }

                    result.add(IndexedNoteMetadata(noteId, updatedMillis))
                }
            }
        }
    }
    return result
}
```

## When to Use What

| Field Type | Use Case | Read Method |
|------------|----------|-------------|
| `StringField` | IDs, exact match strings | `storedFields.document()` or TermsEnum |
| `NumericDocValuesField` | Timestamps, counters, sorting | `getNumericDocValues()` |
| `LongPoint` | Range queries only | Query-time only (not readable) |
| `StoredField` | Values to retrieve but not search | `storedFields.document()` |

## Adding a New Numeric Field (e.g., os_updated_millis)

1. **Add to IndexDocumentFieldName enum:**
   ```kotlin
   OS_UPDATED_MILLIS("os_updated_millis", AnalyzerType.KEYWORD),
   ```

2. **Index in IndexDocumentFactory:**
   ```kotlin
   doc.add(NumericDocValuesField(IndexDocumentFieldName.OS_UPDATED_MILLIS.fieldName, note.osUpdatedMillis))
   ```

3. **Read via DocValues:**
   ```kotlin
   val osUpdatedDocValues = leafReader.getNumericDocValues("os_updated_millis")
   val osUpdatedMillis = if (osUpdatedDocValues?.advanceExact(docId) == true) {
       osUpdatedDocValues.longValue()
   } else {
       0L
   }
   ```
