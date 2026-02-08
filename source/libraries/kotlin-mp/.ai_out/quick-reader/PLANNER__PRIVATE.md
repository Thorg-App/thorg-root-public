# PLANNER PRIVATE NOTES

## Key Findings

### 1. OS_UPDATED_MILLIS Already Indexed
- Location: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexDocumentFactory.kt`
- Line 73: `doc.add(NumericDocValuesField(IndexDocumentFieldName.OS_UPDATED_MILLIS.fieldName, note.osUpdatedMillis))`
- Field name: "os_updated_millis"
- IndexDocumentFieldName.OS_UPDATED_MILLIS already exists

### 2. NOTE_ID Already Indexed  
- StringField with Store.YES (enables both TermsEnum and StoredFields retrieval)
- Field name: "note_id"

### 3. Reference Implementation
- `thorgSandbox/src/jvmMain/kotlin/com/benchmark/lucene/reading/LuceneIndexNoteIdReader_TermsEnum.kt`
- `readAllNoteMetadata()` method shows exact algorithm

### 4. Pattern for Interface/Impl Split
- Interface in: `thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/`
- Implementation in: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/`
- Naming: Interface `XxxFactory`, Implementation `XxxFactoryImpl`

### 5. DirectoryLuceneIndex Usage
- Use `toJavaPath()` extension from `com.asgard.core.file.toJavaPath`
- Located at `asgardCore/src/jvmMain/kotlin/com/asgard/core/file/DirectoryJVMExtensions.kt`

### 6. Testing Approach
- Unit tests: `AsgardDescribeSpec` with GIVEN/WHEN/THEN
- Put tests in jvmTest

## Decision Points

1. **Data Class Location**: Put in commonMain since NoteId is a typealias in commonMain
2. **Interface Simplicity**: Single method `readAll()` returning List
3. **No OutFactory dependency**: This is a simple reader, no logging needed in interface
4. **Thread-safety**: DirectoryReader is thread-safe for reads, but use `.use{}` for cleanup
