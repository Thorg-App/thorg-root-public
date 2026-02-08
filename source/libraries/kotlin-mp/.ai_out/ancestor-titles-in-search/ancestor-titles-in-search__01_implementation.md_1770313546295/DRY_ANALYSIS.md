# DRY Analysis for Ancestor Titles in Search Implementation

## Summary

**No DRY violations found** in the ancestor titles implementation.

## Files Analyzed

### Production Code
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/NoteNameIndexImpl.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/DescendantNotifierToReindex.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexDocumentFactory.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/config/SearchBoostConfig.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/SearchBoostConfigExtensions.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/data/IndexDocumentFieldName.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/QueryFactory.kt`

### Test Code
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/NoteNameIndexAncestorDescendantTest.kt`
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/focusedTests/AncestorTitleSearchIntegTest.kt`
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/focusedTests/DescendantReindexOnTitleChangeIntegTest.kt`
- FakeNoteNameIndex in `IsNoteEligibleForCreationLogicTest.kt` and `NewNoteInSearchEligibilityCheckerTest.kt`

## Analysis Details

### 1. SearchBoostConfig and IndexDocumentFieldName

The `SearchBoostConfig` data class and `IndexDocumentFieldName` enum have parallel structures (one boost property per field). This is an **intentional trade-off** explicitly documented in the code:

```kotlin
/**
 * Note: This config creates knowledge duplication with
 * IndexDocumentFieldName enum (ref.anchor_point.EJMmTPjCzeaUatgmS3gmN5nU.E).
 * Trade-off: Compile-time safety (exhaustive when) over perfect DRY.
 */
```

The `SearchBoostConfigExtensions.getBoostFor()` function uses an exhaustive `when` expression, ensuring that if a new field is added to `IndexDocumentFieldName`, a compile-time error will force the developer to add the corresponding boost property. This is **deliberate design** that prioritizes compile-time safety over DRY.

**Verdict:** Not a DRY violation - intentional trade-off for compile-time safety.

### 2. ANCESTOR_TITLE_BOOST_SCALE_FACTOR

The boost calculation for ancestor titles uses a named constant:

```kotlin
companion object {
    /** Ancestor title matches are less specific than direct title matches. */
    const val ANCESTOR_TITLE_BOOST_SCALE_FACTOR = 0.8f
}
```

Both `titleWithAncestorsBoost` and `titleWithAncestorsExactBoost` use this constant, expressing the single concept "ancestor matches should be scaled down" in one place.

**Verdict:** Good DRY practice - single constant expresses the knowledge.

### 3. FakeNoteNameIndex Implementations

Two test files contain private `FakeNoteNameIndex` classes with similar method implementations. However:

- **Different Knowledge**: The `notesForName()` implementations differ significantly:
  - `IsNoteEligibleForCreationLogicTest.kt` version supports vault-aware mode with `notesWithVaults` parameter
  - `NewNoteInSearchEligibilityCheckerTest.kt` version is simpler, only supporting name existence checking

- **Would They Change Together?** No. If note eligibility logic changes vs search eligibility logic changes, these fakes would evolve independently.

- **Private Scope**: Both are private to their test files, minimizing coupling.

**Verdict:** Not a DRY violation - these represent different test requirements. The shared boilerplate (interface method implementations returning defaults) is the cost of implementing the interface, not duplicated domain knowledge.

### 4. titleWithAncestors Field Creation

In `IndexDocumentFactory.buildDocument()`:

```kotlin
val titleWithAncestors = noteNameIndex.ancestorsAndMe(note)
    .map { it.title }
    .joinToString("/")
doc.add(typicalTextField(IndexDocumentFieldName.TITLE_WITH_ANCESTORS, titleWithAncestors))
doc.add(exactMatchField(IndexDocumentFieldName.TITLE_WITH_ANCESTORS_EXACT, titleWithAncestors))
```

The `titleWithAncestors` value is computed once and used twice. This is correct - both fields need the same computed value.

**Verdict:** Good practice - compute once, use twice.

### 5. DescendantNotifierToReindex

Clean implementation with no duplicated logic. The class has a single responsibility and delegates appropriately.

**Verdict:** No DRY issues.

### 6. Test Code Structure

Tests follow GIVEN/WHEN/THEN pattern consistently. The `createIndex()` helper function in unit tests prevents duplication. Integration tests use `ThorgKernelDescribeSpec` appropriately.

**Verdict:** Good test structure, no DRY issues.

## Conclusion

The implementation follows DRY principles well:

1. Named constants (`ANCESTOR_TITLE_BOOST_SCALE_FACTOR`) capture single pieces of knowledge
2. Intentional trade-offs for compile-time safety are documented
3. Test doubles represent different knowledge despite surface similarity
4. Computed values are reused appropriately

**No fixes required.**
