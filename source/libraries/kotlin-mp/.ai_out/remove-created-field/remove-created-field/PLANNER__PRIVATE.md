# PLANNER Private Context

## Research Completed

### Key Findings

1. **Interface Definition**: `Note.kt` defines `suspend fun createdMillis(): Long` at lines 147-149

2. **Implementations**:
   - `NoteImpl.kt` line 90: `override suspend fun createdMillis(): Long = shallowParsed.fmCreatedMillis`
   - `StubNoteImpl.kt` line 108: returns 0
   - `FakeNote.kt` line 78: `TODO("Not yet implemented")`

3. **Data Flow**:
   - `NoteShallowParserL1.kt` extracts `fmCreatedMillis` from frontmatter at line 81
   - `ShallowParsedData.kt` stores `fmCreatedMillis` at line 53
   - `NewNoteFactoryImpl.kt` writes `created` to new notes at line 171

4. **Index Integration**:
   - `IndexDocumentFieldName.CREATED_MILLIS` at line 86
   - `IndexDocumentFactory.kt` adds to index at line 63
   - `SearchBoostConfig.createdMillisBoost` at line 30

5. **Visit History Usage**:
   - `UnresolvedPendingVisitEventProcessorImpl.kt` uses `createdMillis()` for "close vicinity to create" optimization at lines 260-289

6. **Logging**:
   - `ValType.CREATED_MILLIS` in `asgardCore/.../ValType.kt` at line 225

7. **Documentation**:
   - `t.ext.data.type.note.frontmatter.field.created.md`
   - `t.ext.data.type.note.frontmatter.field.md` references it

8. **Test Files**:
   - `note_invalidCreated_ISO8601.md` and `note_invalidCreated_Missing.md` for validation tests
   - Multiple test files contain `created:` in inline YAML

### Critical Dependencies
- Remove from `Note` interface FIRST - this triggers compile errors everywhere
- `IndexDocumentFieldName` enum removal will trigger exhaustive when errors
- `ShallowParsedData` field removal will break `NoteImpl`

### Design Decisions Made
- Remove "close vicinity to create" feature entirely (not substitute with updatedMillis)
- Delete documentation note (not deprecate)
- Update test data to remove created field

## Files Researched
- All Note implementations
- ShallowParsedData and parsing
- Index document factory and field names
- Search boost config
- Visit history processor
- ConcernAnalyzer
- Test utilities and test files
- Documentation notes

## Completion Status
Plan created at: `.ai_out/remove-created-field/remove-created-field/PLAN.md`
