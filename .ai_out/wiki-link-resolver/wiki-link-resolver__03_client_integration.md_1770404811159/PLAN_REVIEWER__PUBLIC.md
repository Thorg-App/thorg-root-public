# Plan Review: Phase 03 Client Integration

## Executive Summary

This is a well-structured, pattern-consistent plan that closely follows established codebase conventions (`VaultThorgServerClient`, `MarkdownEditorThorgServerClient`). The plan correctly addresses all acceptance criteria from the task spec, properly separates concerns (grouping HTTP client vs. domain resolver), and proposes adequate test coverage. I have a few minor observations but no blocking issues.

## Critical Issues (BLOCKERS)

None.

## Major Concerns

None. The plan is straightforward, pattern-consistent, and appropriately scoped.

## Minor Issues with Inline Corrections

### 1. DTO Placement Pattern Inconsistency (MINOR - Acceptable)

- **Observation:** The `MarkdownEditorThorgServerClient` defines its DTOs inline in the interface file, while `VaultThorgServerClient` uses `data/`. The plan follows the `VaultThorgServerClient` pattern with `data/wikiLinkResolver/`.
- **Assessment:** This is the better choice. The wiki link resolver DTOs are pure TypeScript interfaces (no Kotlin/JS type aliases like `MarkdownEditorThorgServerClient` uses), so placing them in `data/wikiLinkResolver/` follows the cleaner established pattern. No change needed.

### 2. Request Building Could Use a Helper (MINOR - Acceptable as-is)

- **Observation:** In `ThorgServerWikiLinkResolver`, the request-building code (`{ target: wikiLinkTarget.target, alias: wikiLinkTarget.alias, selectedNoteId: wikiLinkTarget.selectedNoteId }`) is duplicated across both `getMetadataForWikiLink` and `getTransclusionContent`.
- **Suggestion:** Extract a private `toApiRequest(wikiLinkTarget: WikiLinkTarget): WikiLinkResolverApiRequest` method. This is minor (only 2 occurrences, very short), but it would be DRY and make intent clearer.
- **Verdict:** Acceptable either way. Implementer can choose. If extracted, it keeps the two methods as pure one-liner delegations.

### 3. Test Case 5 ("Request passes alias") Already Covered (MINOR)

- **Observation:** Test case 5 (alias passthrough) and test case 4 (selectedNoteId passthrough) are listed separately. In practice, the request-building test is the same logic -- both just verify fields are forwarded. The "single result" test (case 1) could already assert on request passthrough.
- **Suggestion:** Consider combining request-passthrough verification into the main test cases rather than separate tests, to avoid near-duplicate test setups. However, one-assert-per-test is a project guideline, so separate tests are also defensible.
- **Verdict:** Acceptable as planned. The test names are descriptive and each tests a distinct field.

### 4. VaultThorgServerClientImpl.test.ts Has Two Asserts Per Test (MINOR - Pattern Note)

- **Observation:** The existing `VaultThorgServerClientImpl.test.ts` pattern has two assertions per test: one for the URL/request and one for the return value. The plan follows this pattern for Phase F tests. This slightly deviates from the "one assert per test" guideline but matches the established pattern.
- **Verdict:** Follow the established pattern. Consistency with existing tests is more important here.

## Simplification Opportunities (PARETO)

The plan is already appropriately simple. No over-engineering detected.

- 12 files (5 new, 4 modified, 2 new test, 1 new barrel) is the minimum for this feature following established patterns.
- The architecture (grouping client + resolver wrapper) mirrors existing patterns exactly.
- No abstraction layers beyond what is already established.

## Verification of Technical Accuracy

### URL Paths - CORRECT

From `ThorgServerConstants.kt`:
- `ThorgServerConstants.VSC.PerView.WikiLinkResolver.PATH` = `/vsc/api/per-view/wiki-link-resolver`
- `ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.METADATA` = `/metadata`
- `ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.TRANSCLUSION_CONTENT` = `/transclusion-content`

Plan uses (without leading slash, matching existing convention):
- `'vsc/api/per-view/wiki-link-resolver/metadata'` -- CORRECT
- `'vsc/api/per-view/wiki-link-resolver/transclusion-content'` -- CORRECT

This matches how `MarkdownEditorThorgServerClientImpl` uses `'vsc/api/per-view/active-markdown-editor/change-from-native'` etc.

### DTO Field Mapping - CORRECT

| Kotlin DTO | Plan TS Interface | Match? |
|------------|-------------------|--------|
| `WikiLinkResolverApiRequest(target: String, alias: String? = null, selectedNoteId: String? = null)` | `{ target: string, alias?: string \| null, selectedNoteId?: string \| null }` | YES |
| `WikiLinkResolverMetadataApiResponse(items: List<WikiLinkResolvedNoteApiItem>)` | `{ items: WikiLinkResolvedNoteApiItem[] }` | YES |
| `WikiLinkResolvedNoteApiItem(title, id, vaultName, path)` all `String` | `{ title: string, id: string, vaultName: string, path: string }` | YES |
| `WikiLinkResolverTransclusionApiResponse(items: List<WikiLinkResolvedTransclusionApiItem>)` | `{ items: WikiLinkResolvedTransclusionApiItem[] }` | YES |
| `WikiLinkResolvedTransclusionApiItem(title, id, vaultName, path, rawMarkdownWithoutFrontmatter)` | `{ title: string, id: string, vaultName: string, path: string, rawMarkdownWithoutFrontmatter: string }` | YES |

### Domain Type Mapping - CORRECT

The mapping from API DTOs to domain types (`WikiLinkMetadata`, `TransclusionNote`, `NoteContent`) is accurately described. The `as NotePath` branding for the `path` field is correct -- this is the standard branding pattern in this codebase.

### Barrel Exports - CORRECT

- `data/wikiLinkResolver/index.ts` barrel -- matches `data/graph/index.ts`, `data/health/index.ts` pattern.
- `data/index.ts` addition of `export * from './wikiLinkResolver'` -- matches `export * from './graph'`, `export * from './health'`.
- `thorgClient/index.ts` additions -- matches existing exports for `VaultThorgServerClient`, `DevThorgServerClient`.
- `thorgClient/impl/index.ts` addition -- matches existing exports.

### Registration in ThorgServerClient - CORRECT

- Interface gets `readonly wikiLinkResolverClient: WikiLinkResolverThorgServerClient` -- matches `readonly vaultClient`, `readonly devClient`, `readonly activeMarkdownEditorClient` pattern.
- Impl wires `new WikiLinkResolverThorgServerClientImpl(l0Client)` -- matches `new VaultThorgServerClientImpl(l0Client)` etc.

## Acceptance Criteria Alignment

| Criterion | Covered? | Notes |
|-----------|----------|-------|
| `WikiLinkResolverThorgServerClient` interface and impl exist | YES | Phase B + C |
| `ThorgServerWikiLinkResolver` implements `WikiLinkResolver` | YES | Phase E |
| TS DTOs mirror server-side DTOs | YES | Phase A, field-by-field verified above |
| Grouping client registered in `ThorgServerClient` / `ThorgServerClientL1Impl` | YES | Phase D |
| URL paths match `ThorgServerConstants` values | YES | Verified above |
| Unit tests cover all resolution scenarios | YES | Phase G: single, multi, empty, selectedNoteId, alias |
| `NotePath` type correctly applied | YES | Phase E with `as NotePath` cast |
| All existing tests pass | YES | Manual verification step documented |

## Strengths

1. **Pattern fidelity**: The plan precisely mirrors `VaultThorgServerClient` / `VaultThorgServerClientImpl` patterns. An implementer can use those files as direct templates.
2. **Clean separation of concerns**: Grouping HTTP client handles wire protocol; `ThorgServerWikiLinkResolver` handles domain mapping. This follows SRP correctly.
3. **Thorough test plan**: 8 test cases covering happy paths, edge cases (empty), and field passthrough verification. The mock targets are correct (grouping client interface for resolver tests, L0 client for impl tests).
4. **Clear DTO placement rationale**: The plan explains WHY DTOs go in `data/wikiLinkResolver/` rather than inline.
5. **Explicit handling of `NotePath` branding**: The plan correctly identifies this as a boundary concern and places it in the resolver mapping layer.
6. **Implementation ordering is correct**: Dependencies are properly sequenced (A->B->C->D->E->F/G).
7. **Error handling approach is sound**: Letting L0 errors propagate is correct -- no need for custom error handling.

## Verdict

- [x] APPROVED
- [ ] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**PLAN_ITERATION can be skipped.** The plan is ready for implementation.

The minor suggestion about extracting a `toApiRequest` helper is a nice-to-have that the implementer can decide on during implementation. It does not warrant a plan revision cycle.
