# Plan Reviewer Public Context

## Review Verdict

**APPROVED WITH MINOR REVISIONS**

The plan is technically sound and well-structured. One critical gap must be addressed before implementation.

## Critical Gap Identified

### Missing File: NewNoteFactoryImpl
**Location**: `thorgCore/src/commonMain/kotlin/com/thorg/core/mutate/newNote/impl/NewNoteFactoryImpl.kt`

**Issue**: This file constructs `ShallowParsedDataImpl` (lines 114-133) but is not included in the plan. Adding `osUpdatedMillis` to the data class will break this constructor call.

**Required Fix**: Add as file #10 in plan with this change:
```kotlin
// In createNewNoteFromFormattedDataWithoutFileWrite():
val shallowParsedData = ShallowParsedDataImpl(
  // ... existing fields ...
  fmUpdatedMillis = (frontMatter.get("updated") as InternalYamlLiteral).value.toLong(),
  fmCreatedMillis = (frontMatter.get("created") as InternalYamlLiteral).value.toLong(),
  osUpdatedMillis = currentMillis(),  // ADD - approximation for new notes not yet on disk
  fileNameWithoutExtensionLowercase = fileMetadata.fileNameWithoutExtensionLowercase,
  // ... rest of fields ...
)
```

**Rationale**: New notes created via `NewNoteFactory` don't exist on disk yet, so we can't read the OS timestamp. Using `currentMillis()` is a reasonable approximation - the file will be written milliseconds later with nearly identical timestamp. This is simpler than refactoring to read the timestamp after file write.

## Key Validations Performed

### 1. NumericDocValuesField Correctness ✅
**Validated against**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/thorgSandbox/src/jvmMain/kotlin/com/benchmark/lucene/reading/PSEUDO_CODE.md`

The plan correctly identifies NumericDocValuesField as the right Lucene field type. The PSEUDO_CODE shows the exact usage pattern:
```kotlin
// TermsEnum → docId → NumericDocValues lookup
if (updatedMillisDocValues.advanceExact(docId)) {
    val timestamp = updatedMillisDocValues.longValue()
}
```

This confirms that LongPoint is NOT needed (correctly excluded from plan).

### 2. Note Implementation Completeness ✅
All Note implementations covered:
- ✅ Note interface - adding property
- ✅ NoteImpl - delegating to shallowParsed
- ✅ StubNoteImpl - returning 0
- ✅ AbstractNote - no changes needed (provides no time properties)

### 3. Constructor Call Sites
**Found 3 call sites** for ShallowParsedDataImpl:
1. ✅ NoteShallowParserL1Impl - covered in plan (file #3)
2. ❌ NewNoteFactoryImpl - **NOT covered** (requires addition)
3. ✅ NoteTestUtil - covered in plan (file #9)

### 4. Field Order Verification ✅
Plan specifies adding `osUpdatedMillis` after `fmCreatedMillis` (position 11 in constructor). This is correct and groups time-related fields logically.

## Strengths of the Plan

1. **Correct Lucene field type** - NumericDocValuesField validated against benchmark code
2. **Clean layering** - Changes flow through proper architecture layers
3. **PARETO-aligned** - Only adds what's needed, no over-engineering
4. **Consistent patterns** - Follows existing field naming and documentation style
5. **Complete interface coverage** - All Note implementations identified and addressed
6. **Proper stub handling** - Returns 0 for stubs (consistent with other time fields)

## Simplification Opportunities

### Test Focus Recommendation
The plan proposes 3 test levels. Consider focusing on integration test primarily:

**HIGH PRIORITY**: Integration test verifying NumericDocValuesField readable via termsEnum
**MEDIUM PRIORITY**: Shallow parser test (validates timestamp capture)
**LOW PRIORITY**: Note property test (skip - trivial getter delegation)

**Rationale**: Following PARETO (80/20), the integration test delivers most value. Unit tests for trivial getters add little confidence.

## Changes Required Before Proceeding

1. **MUST ADD**: NewNoteFactoryImpl to plan (file #10) with `osUpdatedMillis = currentMillis()`
2. **SHOULD VERIFY**: Run `rg "ShallowParsedDataImpl\(" -A 20` to confirm no other call sites exist
3. **SHOULD CONSIDER**: Focus test effort on integration test over unit tests

## Files Updated Count

**Current plan**: 8 implementation files + 1 test file = 9 files
**After adding NewNoteFactory**: 9 implementation files + 1 test file = 10 files

## Architecture Impact

**NONE** - Clean addition, no breaking changes to architecture.

- Maintains layer separation
- No new dependencies
- Follows existing patterns
- Enables future incremental re-indexing feature

## Risk Assessment

**LOW RISK** after addressing NewNoteFactory gap:
- Changes are straightforward property additions
- Pattern already exists (fmUpdatedMillis, fmCreatedMillis)
- NumericDocValuesField usage validated by benchmark
- No thread safety concerns (immutable data)

## Recommendation

**Fix the NewNoteFactory gap, then proceed with confidence.**

The plan is well-thought-out and demonstrates good architectural understanding. The missing call site is a minor oversight with a simple solution.
