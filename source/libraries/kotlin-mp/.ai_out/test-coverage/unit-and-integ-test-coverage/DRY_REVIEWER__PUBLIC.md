# DRY Review: New Test Files

**VERDICT: MINOR_VIOLATIONS**

Two findings worth noting. One is a genuine knowledge duplication that should be fixed (Finding 1). The other is a borderline case flagged for awareness but likely acceptable under 80/20 (Finding 2).

---

## Finding 1: `NameIndexTestFixture` duplicates `NoteNameIndexDirectTest` setup infrastructure

**Severity: MEDIUM -- Knowledge Duplication**

### What

`NameIndexTestFixture` (`thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/impl/NameIndexTestFixture.kt`) duplicates essentially all of the test infrastructure setup from `NoteNameIndexDirectTest` (`thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/NoteNameIndexDirectTest.kt`).

Both files construct the same dependency graph for note creation in tests:

| Component | `NameIndexTestFixture` | `NoteNameIndexDirectTest` |
|-----------|----------------------|--------------------------|
| `VaultImpl` | Lines 40-43 | Lines 43-46 |
| `NoteIdIndexImpl` | Line 47 | Line 48 |
| `LinkIndexBundle` | Lines 48-53 | Lines 49-54 |
| `LinkIndex` | Line 54 | Line 55 |
| `ContextResolver` | Line 55 | Line 56 |
| `VisitHistoryCacheReader` mock | Line 56 | Line 57 |
| `NoteSupportProvidersWithoutNameIndex` | Lines 58-63 | Lines 58-64 |
| `NoteNameIndex` | Line 66 | Line 65 |
| `NoteSupportProviders` | Lines 68-72 | Lines 69-73 |
| `NewNoteFactory` / `NewNoteFactoryImpl` | Lines 77-82 | Lines 76-82 |
| `makeNote` / `makeNoteInMemory` | Lines 85-91 | Lines 240-250 (top-level function) |

### Why this is knowledge duplication

Both represent the same knowledge: "how to set up the infrastructure needed to create in-memory Note objects for unit testing the name index." If any dependency in this chain changes (e.g., `NoteSupportProviders.create` gains a new parameter, or `NewNoteFactory.standard` changes its signature), **both files must be updated identically**. This is the textbook definition of knowledge duplication per the Pragmatic Programmer.

### Recommended Fix

The `NameIndexTestFixture` already extracts this infrastructure properly. `NoteNameIndexDirectTest` should be refactored to use `NameIndexTestFixture` instead of re-creating the same dependency graph inline. The fixture was likely created after the direct test, so this is simply a case of the older code not being updated to use the new shared abstraction.

Concretely:
1. Refactor `NoteNameIndexDirectTest` to instantiate `NameIndexTestFixture(outFactory)` and use `fixture.makeNote(...)` instead of `makeNoteInMemory(...)`.
2. Remove the duplicated setup code and the `makeNoteInMemory` top-level function from `NoteNameIndexDirectTest`.

---

## Finding 2: Repeated `ArrivalStep` construction in `ResultAccumulatorTest`

**Severity: LOW -- Borderline, acceptable under 80/20**

### What

`ResultAccumulatorTest` (`thorgCore/src/jvmTest/kotlin/com/thorg/core/graph/traverserL1/impl/ResultAccumulatorTest.kt`) constructs `ArrivalStep` objects 8 times with a very similar pattern:

```kotlin
ArrivalStep(
    fromNoteId = originNoteId,
    toNoteId = targetNoteId,
    linkType = GraphLinkType.EMBED,
    remainingDepthAtThisStep = 4,
    evaluatedNoteLink = null,
)
```

Most calls differ only in `fromNoteId`, `toNoteId`, `linkType`, or `remainingDepthAtThisStep`.

### Why this is borderline

A helper like `arrivalStep(from, to, linkType, depth)` with sensible defaults would reduce boilerplate. However, the `ArrivalStep` constructor itself is already a data class with named parameters, so the "helper" would essentially be a thin wrapper. Each test scenario uses slightly different parameter combinations, and the explicit construction makes each test case self-documenting.

Under 80/20, the readability benefit of extraction is marginal relative to the effort and the minor indirection it introduces. **No action recommended** unless the `ArrivalStep` constructor signature changes, at which point a helper factory method would become worthwhile.

---

## Items NOT flagged (reviewed and found acceptable)

The following patterns were reviewed and determined NOT to be DRY violations:

1. **`val fixture = NameIndexTestFixture(outFactory)` repeated across `AdditionLogicTest`, `DeletionLogicTest`, `UpdateLogicTest`**: This is proper test isolation. Each `describe` block creates its own fixture to avoid shared mutable state. This is the correct pattern.

2. **`deletedStubs.map { it.noteNameLowercase }` repeated 4 times in `DeletionLogicTest`**: Each usage is in a different `it` block within a different scenario. This is a one-liner idiomatic Kotlin assertion helper, and extracting it would hurt readability more than it helps.

3. **`yamlMap(...)` and `combinedKeysOf(...)` helpers in `NoteFrontMatterMergerTest`**: These are already properly extracted as local helper functions. Good DRY application.

4. **`stubVaultChecker(...)`, `toIndexEntry(...)`, `toDeindexEntry(...)`, `stagedResult(...)` in `ProcessingDeciderTest`**: Already properly extracted as local helper functions. Good DRY application.

5. **Cross-file patterns** (e.g., all files using `AsgardDescribeSpec`, `shouldBe`, GIVEN/WHEN/THEN): These are standard test framework conventions, not knowledge duplication.

6. **`MutableSynchronizedSetTest` creating `MutableSynchronizedSet<String>()` in each describe block**: Proper test isolation, not duplication.

---

## Action Items

| # | Action | Priority | Files |
|---|--------|----------|-------|
| 1 | Refactor `NoteNameIndexDirectTest` to use `NameIndexTestFixture` instead of duplicating the setup infrastructure | MEDIUM | `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/NoteNameIndexDirectTest.kt`, `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/nameIndex/impl/NameIndexTestFixture.kt` |
