# Plan Review -- Phase 02: Server (Wiki Link Resolver)

## Executive Summary

The plan is well-structured, follows established codebase patterns closely, and makes the correct architectural decision (Option B: domain types in model, DTOs in serverInterface). There are two issues that need correction before implementation: (1) the task spec mentions a `WikiLinkResolverOperations` interface that the plan rightfully omits, but this deviation should be explicitly called out; (2) the `@Introspected` annotation usage on the request DTO needs adjustment to match the actual codebase pattern for response DTOs. Overall, the plan is ready for implementation with minor revisions.

## Critical Issues (BLOCKERS)

None.

## Major Concerns

### 1. `@Introspected` Annotation Inconsistency on Response DTOs

- **Concern:** The plan specifies `@Serializable @Serdeable` on response DTOs but `@Serializable @Serdeable @Introspected` on the request DTO. In the actual codebase, response DTOs in `serverInterface/data/response/` use only `@Serdeable` (e.g., `AwaitSettledApiResponse`, `DirectoryMonitoringHealthResponse`), while some also use `@Serializable` (vault and newNote replies). Request DTOs consistently use `@Introspected`. The plan correctly puts `@Introspected` only on the request -- this is good.

- **However:** The plan also adds `@Serializable` and `AsgardSerializable` to the request DTO (following `ByExactNameApiRequest`). This is only needed if the request needs kotlinx serialization (e.g., for non-Micronaut JSON handling, or for use as a KMP shared type). Since these DTOs are JVM-only and consumed only by Micronaut, `@Serdeable` alone should suffice for the request, and `@Serializable + AsgardSerializable + toJson()` adds unnecessary boilerplate.

- **Suggestion:** For the request DTO, consider whether `AsgardSerializable` with `toJson()` is actually needed. If it is only consumed by Micronaut's `@Body` deserialization, `@Serdeable @Introspected` is sufficient. If it needs to be serialized on the client side for tests, then keep `@Serializable`. Check whether the integ test sends the request via `HttpRequest.POST(path, request)` -- Micronaut's HTTP client will serialize it if `@Serdeable` is present.

### 2. Response DTOs: `@Serializable` Might Not Be Needed

- **Concern:** The plan uses `@Serializable @Serdeable` on response DTOs. In the codebase, simpler response DTOs like `AwaitSettledApiResponse` and `DirectoryMonitoringHealthResponse` use only `@Serdeable`. The `@Serializable` (kotlinx) annotation is only present on response DTOs that also serve as shared KMP types (vault, newNote). Since these wiki link resolver DTOs are explicitly JVM-only, `@Serdeable` alone should be sufficient.

- **Suggestion:** Use only `@Serdeable` on response DTOs (matching `AwaitSettledApiResponse` pattern). Add `@Serializable` only if there is a concrete need for kotlinx serialization.

## Simplification Opportunities (PARETO)

### 1. Request DTO: Drop `AsgardSerializable` Implementation

- **Current approach:** `WikiLinkResolverApiRequest` implements `AsgardSerializable` with `toJson()`, following `ByExactNameApiRequest`.
- **Simpler alternative:** Just use `@Serdeable @Introspected data class WikiLinkResolverApiRequest(...)` without `AsgardSerializable`.
- **Value:** Less boilerplate. The `toJson()` method is not needed for a JVM-only DTO that is only deserialized from HTTP request bodies. If the integ test needs to serialize a request, Micronaut's test HTTP client handles that via `@Serdeable`.

### 2. Consider Collapsing Two Response Files Into One

- **Current approach:** Two separate files for `WikiLinkResolverMetadataApiResponse.kt` and `WikiLinkResolverTransclusionApiResponse.kt`.
- **Simpler alternative:** Since both are small, tightly related DTOs for the same feature, a single `WikiLinkResolverApiResponse.kt` file containing both response types + both item types + both mapping extension functions would be simpler and consistent with the "interface + impl in same file" KISS decision already made for the model.
- **Value:** Fewer files, easier to find all response types in one place. However, this is a minor point -- separate files also have merit for SRP. The planner should decide.

## Minor Suggestions

### 1. `selectedNoteId` Filtering: Consider Edge Case

The plan says "if `selectedNoteId` is provided, filter to matching note." The filtering logic should use `note.id == selectedNoteId` (since `NoteId` is a `String` typealias). Confirm this is the intended semantic: when `selectedNoteId` is provided, return ONLY notes whose `id` matches. This means if a target name matches 3 notes and `selectedNoteId` matches one of them, only 1 is returned. If `selectedNoteId` does not match any of the name-matched notes, the result is an empty list. Test scenario #5 covers this.

### 2. URL Path: Task Spec vs Plan Discrepancy

The task spec example says `/vsc/wiki-link-resolver/metadata`, but the plan uses `/vsc/api/per-view/wiki-link-resolver/metadata`. The plan's version is correct because it follows the established `VSC.PerView` pattern (`/vsc/api/per-view/...`). The task spec's example URL was approximate. The plan is right here.

### 3. Test Scenario Coverage

The 8 unit test scenarios are comprehensive and well-structured. One additional scenario could be valuable:

- **GIVEN** target name is empty string **WHEN** any method is called **THEN** returns empty list (or whatever `NoteNameIndex.notesForName("")` returns). This tests a boundary condition.

However, this is genuinely minor -- the existing 8 scenarios cover the core behaviors.

### 4. Integration Test: Consider Using Typed Response Instead of String

The integ test plan (Phase G, tests #4-#6) follows the existing `MarkdownEditorAutoCompleteControllerIntegTest` pattern of checking `String` body contains expected field names. An alternative is to deserialize into the actual response DTO type, which gives compile-time safety. However, following the existing pattern is a valid choice for consistency.

## Strengths

1. **Correct architectural decision (Option B):** Domain types in model, API DTOs in serverInterface, controller maps between them. This cleanly separates concerns and follows the established `MarkdownEditorChangeController` pattern (`result.toNativeEditorApiResponse()`).

2. **No Operations interface:** The plan correctly identifies that VSC controllers do NOT use Operations interfaces. Grep confirms zero `Operations` references in the `controller/vsc/` directory. This is a valid deviation from the task spec.

3. **Follows existing patterns precisely:** The controller structure mirrors `MarkdownEditorAutoCompleteController` exactly (same constructor pattern, `withRequestContext(out)` wrapper, `ThorgKernel` + `OutFactory` dependencies).

4. **DRY helper in model:** The `resolveNotes(target, selectedNoteId)` private helper avoids duplicating the lookup+filter logic between the two public methods.

5. **Correct wiring location:** The plan correctly identifies the exact lines in `ThorgKernelBuilder.kt` where `wikiLinkAutoCompleteModel` is created and `VSCInternalAPIImpl` is constructed, making it easy to add the new model alongside.

6. **Test placement is correct:** Unit tests in `thorgCore/src/jvmTest/`, integration tests in `thorgServer/src/test/`. Both use the correct base classes (`AsgardDescribeSpec` and `MicronautAsgardDescribeSpec` respectively).

7. **Clear phase dependencies:** The implementation order is logical and each phase has clear dependencies and verification steps.

8. **`@SerdeImport` correctly NOT needed:** The plan correctly identifies that since DTOs are in `thorgServer` (same compile unit), `@SerdeImport` registration in `SerdeConfiguration.kt` is unnecessary.

## Deviations from Task Spec (Acknowledged)

| Task Spec Says | Plan Does | Assessment |
|----------------|-----------|------------|
| `WikiLinkResolverOperations` interface for the controller | No Operations interface | **Correct** -- VSC controllers do not use this pattern. The Operations interface concept appears in non-VSC controllers. |
| URL example: `/vsc/wiki-link-resolver/metadata` | Uses `/vsc/api/per-view/wiki-link-resolver/metadata` | **Correct** -- follows established `VSC.PerView` path structure |

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Minor Revisions

1. **Decide on `@Serializable` + `AsgardSerializable` for request DTO:** If not needed (likely not, since this is JVM-only Micronaut), simplify to just `@Serdeable @Introspected`. If keeping it for test convenience, document why.

2. **Use `@Serdeable` only on response DTOs** (drop `@Serializable` unless there is a concrete need for kotlinx serialization).

These are minor annotation adjustments that do not affect the architecture. The implementor can handle them inline. **PLAN_ITERATION can be skipped.**
