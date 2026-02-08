# PLANNER Public Context

## Decisions Made

1. **Capture time at shallow parse**: Get `file.lastModifiedEpochMillis()` during shallow parsing, not lazily.

2. **Only NumericDocValuesField**: No LongPoint needed since we only need termsEnum lookup, not range queries.

3. **Stub notes return 0**: Consistent with existing `updatedMillis`/`createdMillis` behavior.

4. **Field placement**: Added after `fmCreatedMillis` in interfaces for logical grouping of time-related fields.

5. **Newly created notes**: Use `currentMillis()` approximation for notes not yet written to disk.

## Files Identified (11 total)

- 2 data model files (ShallowParsedData, ShallowParsedDataImpl)
- 1 parser file (NoteShallowParserL1)
- 1 factory file (NewNoteFactoryImpl)
- 3 note implementation files (Note, NoteImpl, StubNoteImpl)
- 2 index files (IndexDocumentFieldName, IndexDocumentFactory)
- 2 test utility files (NoteTestUtil, TestShallowParsedDataFactory)

## Key Implementation Notes

- `File.lastModifiedEpochMillis()` already exists in asgardCore
- Data class parameter order matters for ShallowParsedDataImpl
- Must update all existing test utilities that create ShallowParsedDataImpl

## Iteration 1 - Feedback Addressed

- Added NewNoteFactoryImpl (file #10) - uses `currentMillis()` for new notes
- Added TestShallowParsedDataFactory (file #11) - test utility in thorgCoreTestTools
- Added edge case #5 for newly created notes
- Updated implementation order

## Convergence Status

PLANNER signals READY - all critical feedback from PLAN_REVIEWER has been addressed.
