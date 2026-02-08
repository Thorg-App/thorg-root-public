# Pareto Assessment: Phase 02 Server -- Wiki Link Resolver

## Verdict: PROCEED

**Value Delivered:** Server-side wiki link resolution enabling the WYSIWYG editor to resolve `[[target]]` links against real indexed notes -- metadata lookup and transclusion content retrieval via 2 HTTP endpoints.

**Complexity Cost:** 8 new files + 4 modified files. Straightforward layered implementation following established codebase patterns exactly.

**Ratio:** High

---

## Detailed Analysis

### 1. Is each new file justified? Could any be consolidated?

| File | Justified? | Notes |
|------|------------|-------|
| `WikiLinkResolverModel.kt` (interface + domain types) | Yes | Clean interface contract + 2 small data classes. Matches `WikiLinkAutoCompleteModel.kt` pattern. |
| `WikiLinkResolverModelImpl.kt` (implementation) | Yes | Separated from interface per review feedback. Follows existing `kernel/impl/internalApi/vsc/` convention. 63 lines -- minimal. |
| `WikiLinkResolverApiRequest.kt` | Yes | Single request DTO, 19 lines. Must be JVM-only (cannot share KMP DTOs due to JSON List serialization issues). |
| `WikiLinkResolverMetadataApiResponse.kt` | Yes | Response DTO + mapping extension. 38 lines. |
| `WikiLinkResolverTransclusionApiResponse.kt` | Yes | Separate from metadata because it has an additional field (`rawMarkdownWithoutFrontmatter`). 40 lines. Could theoretically merge with metadata response into one file, but the separation follows SRP and keeps each file focused. |
| `WikiLinkResolverController.kt` | Yes | Thin controller, 51 lines. Standard Micronaut pattern matching `MarkdownEditorAutoCompleteController`. |
| `WikiLinkResolverModelImplTest.kt` | Yes | 20 tests covering core business logic. Proportional. |
| `WikiLinkResolverControllerIntegTest.kt` | Yes | 7 integration tests verifying wiring. Proportional. |

**Consolidation opportunity considered and rejected:** The two response DTOs (metadata + transclusion) could share one file, but they represent different API contracts. Keeping them separate is consistent with the codebase pattern and aids discoverability. The cost of the extra file is negligible (40 lines).

**Conclusion:** No unjustified files. No files that should be consolidated.

### 2. Over-engineered abstractions?

**No.** The abstraction structure is:
- `WikiLinkResolverModel` interface -- needed for testability and kernel API contract
- `WikiLinkResolverModelImpl` -- single implementation, 63 lines, straightforward map operations
- Controller -- thin delegation, zero business logic
- DTOs -- flat data classes with `@Serdeable`, no inheritance hierarchies

This is the minimum viable layering for a server endpoint in this codebase. The `WikiLinkAutoCompleteModel` / `MarkdownEditorAutoCompleteController` pair follows the identical pattern, confirming this is the established convention rather than over-engineering.

Notably, the implementor correctly dropped the `WikiLinkResolverOperations` interface from the original plan after confirming that existing VSC controllers do not use operations interfaces. This is a good signal -- the implementor simplified rather than blindly following the spec.

### 3. Domain types + API DTOs split (Option B) -- unnecessary complexity?

**No -- this is the correct choice.** The split is:

- **Domain types** (`WikiLinkResolvedNote`, `WikiLinkResolvedTransclusion`) in `thorgCore` -- used by the model layer
- **API DTOs** (`WikiLinkResolvedNoteApiItem`, etc.) in `thorgServer` -- annotated with `@Serdeable` for Micronaut

The alternative (using domain types directly as API DTOs) would:
1. Couple `thorgCore` to Micronaut annotations -- violating the core constraint that `thorgCore must not include UI or server dependencies`
2. Expose internal domain shape directly to the API, preventing future evolution

The mapping extension functions (`toMetadataApiResponse()`, `toTransclusionApiResponse()`) are clean, 10-line mappers. The "cost" of this split is approximately 80 additional lines of trivial data class code. The benefit is architectural correctness and decoupling.

### 4. Are tests proportional to code complexity?

**Yes.**

- **Model tests (20):** Cover single-match, multi-vault, no-match, selectedNoteId filtering, case-insensitive lookup, transclusion content, stub notes. Each test has one assertion (per project convention). This is thorough without being excessive.
- **Integration tests (7):** Bean registration, URL constant validation, both endpoint HTTP round-trips, field presence verification. Standard wiring confidence tests.
- **Test infrastructure:** `FakeNoteNameIndex` is a focused fake (not a full mock framework), `mockNoteFull` is a clear helper. Both are appropriately scoped to this test file.

One note: The `FakeNoteNameIndex` has many stub methods (required by the interface). The PUBLIC.md mentions "Deferred to DRY_FIXER phase" for extracting this as a shared test utility. This is appropriate -- extracting it now would be premature since we do not yet know if other tests need the same fake.

### 5. Pattern Consistency

The implementation mirrors the existing `WikiLinkAutoComplete` feature stack precisely:

| Layer | WikiLinkAutoComplete | WikiLinkResolver |
|-------|---------------------|-----------------|
| Model interface | `WikiLinkAutoCompleteModel.kt` | `WikiLinkResolverModel.kt` |
| Model impl | `WikiLinkAutoCompleteModelImpl.kt` | `WikiLinkResolverModelImpl.kt` |
| Controller | `MarkdownEditorAutoCompleteController.kt` | `WikiLinkResolverController.kt` |
| URL constants | `VSC.PerView.ActiveMarkdownEditor.Suffix.AUTO_COMPLETE` | `VSC.PerView.WikiLinkResolver.Suffix.METADATA/TRANSCLUSION_CONTENT` |
| Wiring | In `VSCInternalAPI` + `ThorgKernelBuilder` | Same locations |

This pattern consistency reduces cognitive load for anyone navigating the codebase.

### 6. Red Flag Check

| Red Flag | Present? | Assessment |
|----------|----------|------------|
| 5x effort for 10% more capability | No | Effort is proportional to value (2 production endpoints + full test coverage) |
| "We might need this later" justifications | No | Every type and file serves the current feature |
| Configuration complexity exceeding use-case diversity | No | Zero configuration; hardcoded URL paths |
| Implementation complexity exceeding value add | No | ~400 lines of production code for two server endpoints with correct layering |

---

## Summary

Phase 02 delivers exactly what is needed with no excess. The file count (8 new) may appear high in isolation, but each file is small (19-63 lines of production code), follows established patterns, and serves a distinct purpose. The domain/DTO split is architecturally correct given the `thorgCore` independence constraint. Tests are proportional and well-structured.

**Recommendation:** Proceed as-is. No simplification needed.
