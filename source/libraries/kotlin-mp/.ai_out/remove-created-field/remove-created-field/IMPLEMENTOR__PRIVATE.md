# IMPLEMENTOR Private State

## Implementation Status: COMPLETE

All 9 phases implemented successfully.

## Key Implementation Decisions

1. **Visit History Vicinity Feature**: Removed entirely as per plan recommendation (Option A). The "close vicinity to create" optimization has been removed - visit threshold now applies uniformly.

2. **AbstractNote Fallback**: When `updatedMillis() == 0L`, we return 0L directly. Since `updated` is still a required field, this should be safe.

3. **Test Data Cleanup**: Updated inline YAML test strings to remove `created:` for consistency with new behavior.

## Files Changed Summary

### Production Code (16 files)
- Note.kt, NoteImpl.kt, StubNoteImpl.kt, FakeNote.kt, AbstractNote.kt
- ShallowParsedData.kt, NoteShallowParserL1.kt
- NewNoteFactoryImpl.kt, VaultInternalAPIImpl.kt
- IndexDocumentFieldName.kt, IndexDocumentFactory.kt
- SearchBoostConfig.kt, SearchBoostConfigExtensions.kt
- UnresolvedPendingVisitEventProcessorImpl.kt
- ConcernAnalyzer.kt
- ValType.kt

### Test Code (7 files)
- TestShallowParsedDataFactory.kt
- FileTestExtensions.kt
- LinkedTestNote.kt
- ShallowNoteParserImplTest.kt
- NoteUpdated_FrontMatterUpdatedFieldModifiedAccordingly_IntegTest.kt
- NoteTestUtil.kt
- EnsureNoteIndexedLogicIntegTest.kt

### Documentation (1 file)
- t.ext.data.type.note.frontmatter.field.md (edited to remove created reference)

### Deleted Files (4 files)
- note_invalidCreated_ISO8601.md
- note_invalidCreated_Missing.md
- VisitHistory_MinVisitedThreshold_InCloseVicinityToCreate_IntegTest.kt
- t.ext.data.type.note.frontmatter.field.created.md

## Test Results

All relevant tests pass:
- thorgCore:jvmTest - PASSED
- thorgCoreTestTools:jvmTest - PASSED
- asgardCore:jvmTest - PASSED

Pre-existing failure in asgardGit:jvmTest (SSH key test) is unrelated.

## Notes for Future

- If inline test YAML still has `created:` fields elsewhere, they will be silently ignored (backward compatible)
- The `created` field could be reintroduced later if needed with different semantics
