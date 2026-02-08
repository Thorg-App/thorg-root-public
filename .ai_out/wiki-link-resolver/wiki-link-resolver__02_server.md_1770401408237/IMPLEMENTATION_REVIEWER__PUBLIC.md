# Phase 02: Server -- Implementation Review

## Verdict: APPROVED_WITH_CHANGES

Overall this is a well-executed implementation that closely follows the approved plan, adheres to existing codebase patterns, and passes all tests. The code is clean, well-documented, and the controller is appropriately thin. There are two IMPORTANT issues and a few suggestions worth addressing.

---

## Summary

The implementation adds wiki link resolution to the Kotlin server layer:
- `WikiLinkResolverModel` interface + `WikiLinkResolverModelImpl` in `thorgCore`
- Domain result types (`WikiLinkResolvedNote`, `WikiLinkResolvedTransclusion`)
- JVM-only API DTOs with `@Serdeable` in `thorgServer`
- Thin `WikiLinkResolverController` with 2 POST endpoints
- URL constants in `ThorgServerConstants`
- Wiring via `VSCInternalAPI` -> `VSCInternalAPIImpl` -> `ThorgKernelBuilder`
- 16 model unit tests + 7 controller integration tests

All tests pass. No existing tests were removed or modified. All diffs are strictly additive.

---

## CRITICAL Issues

None.

---

## IMPORTANT Issues

### 1. Package placement inconsistency: `WikiLinkResolverModelImpl` lives in the interface package, not the `impl` package

**File:** `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/WikiLinkResolverModel.kt`

The established codebase pattern places implementations in a separate `impl` package:
- `WikiLinkAutoCompleteModel` (interface) -> `kernel/itnernalApi/vsc/`
- `WikiLinkAutoCompleteModelImpl` (impl) -> `kernel/impl/internalApi/vsc/`
- `ThorgMarkdownEditorModel` (interface) -> `kernel/itnernalApi/vsc/`
- `ThorgMarkdownEditorModelImpl` (impl) -> `kernel/impl/internalApi/vsc/`

But `WikiLinkResolverModelImpl` lives in `kernel/itnernalApi/vsc/WikiLinkResolverModel.kt` alongside its interface.

While the plan explicitly chose this as a "KISS decision," it breaks the Principle of Least Surprise -- every other model in this package follows the interface/impl split pattern. When someone looks at the `impl/internalApi/vsc/` package, they will expect to find the implementation there. When they grep for imports, the import path `com.thorg.core.kernel.itnernalApi.vsc.WikiLinkResolverModelImpl` looks wrong because `itnernalApi` is not the `impl` package.

**Recommendation:** Move `WikiLinkResolverModelImpl` to its own file at `kernel/impl/internalApi/vsc/WikiLinkResolverModelImpl.kt` to match the established pattern. The domain result types (`WikiLinkResolvedNote`, `WikiLinkResolvedTransclusion`) can stay in the interface file since they are part of the interface contract.

### 2. Test consistency: `getTransclusionContent` metadata test has multiple assertions in a single `it` block

**File:** `source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/itnernalApi/vsc/WikiLinkResolverModelImplTest.kt` (lines 152-158)

```kotlin
it("THEN returns metadata fields") {
    result shouldHaveSize 1
    result.first().title shouldBe note.title
    result.first().id shouldBe note.id
    result.first().vaultName shouldBe "vault-1"
    result.first().path shouldBe "/vaults/vault-1/transc-note.md"
}
```

The `getMetadataForWikiLink` tests properly split each field assertion into its own `it` block (lines 30-48), but the `getTransclusionContent` test lumps 5 assertions together. Per CLAUDE.md: "Favor one assert per test" and deep memory: "Structure tests with separate `it` blocks for each assertion."

**Recommendation:** Split the transclusion metadata assertions into separate `it` blocks, matching the pattern already used in the `getMetadataForWikiLink` tests in the same file.

---

## Suggestions

### 1. Pre-existing DRY opportunity: `FakeNoteNameIndex` is duplicated 3 times

There are now 3 separate `FakeNoteNameIndex` implementations:
- `WikiLinkResolverModelImplTest.kt` (this PR)
- `IsNoteEligibleForCreationLogicTest.kt` (pre-existing)
- `NewNoteInSearchEligibilityCheckerTest.kt` (pre-existing)

All share the same boilerplate stubs for `childrenOf`, `parentsOf`, `ancestorsAndMe`, `descendantsOf`, `size`, `updateIndexWithNotes`, `dumpDebugStateAsJson`. They differ only in `notesForName`.

This is a pre-existing issue that this PR contributes to. A shared test utility in `thorgCoreTestTools` with a configurable `notesForName` lambda would eliminate this duplication. Not a blocker for this PR, but worth tracking.

### 2. DTO annotation simplification was a good call

The plan reviewer's guidance to use `@Serdeable @Introspected` for request and `@Serdeable` only for responses is correct. This avoids unnecessary `@Serializable` / `AsgardSerializable` annotations for JVM-only DTOs. Well done.

### 3. Integration test could validate deserialized response shape

The integration tests validate response shape via string containment (`body shouldContain "items"`). This matches the existing `MarkdownEditorAutoCompleteControllerIntegTest` pattern, so it's consistent. A stronger approach would deserialize to the actual response type and assert on the structured data, but this is not blocking given pattern consistency.

---

## Documentation Updates Needed

None. The implementation does not introduce concepts requiring CLAUDE.md or deep memory updates.

---

## Test Verification Results

| Test Suite | Result |
|-----------|--------|
| `WikiLinkResolverModelImplTest` (16 tests) | PASS |
| `WikiLinkResolverControllerIntegTest` (7 tests) | PASS |
| `sanity_check.sh` | PASS |
| No existing tests removed or modified | Verified |
