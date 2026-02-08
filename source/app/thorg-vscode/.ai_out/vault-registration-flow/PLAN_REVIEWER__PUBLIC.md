# Plan Review: Vault Registration Flow

## Executive Summary

The implementation plan is well-structured and follows established patterns from `DeregisterVaultHandler`. Layer placement decisions are sound, adhering to the "push logic down" principle. The plan appropriately addresses the two-step flow (existing vault vs. create new) with proper separation of concerns. **Recommend approval with minor revisions.**

## Critical Issues (BLOCKERS)

None identified.

## Major Concerns

### 1. Missing Error Handling Strategy

- **Concern**: The plan mentions server errors in the Risks table but does not explicitly define error handling patterns in the implementation steps.
- **Why**: Server calls (`getVaultListForRegistration`, `registerVault`) can fail. Without explicit error handling, users may see cryptic errors or silent failures.
- **Suggestion**: Add explicit error handling in `RegisterVaultHandler` similar to try/catch patterns, with user-friendly error messages via `UserNotifierL0`. Consider whether errors should be logged (per "don't log and throw" principle - only log at top level OR rethrow).

### 2. Edge Case: Empty Workspace for "Add Existing" Flow

- **Concern**: The plan handles "no workspace folder" only for "Create new vault" flow. What happens if `getVaultListForRegistration()` returns empty because there's no workspace?
- **Why**: Server behavior when no workspace is open may differ from "workspace open but no unregistered vaults."
- **Suggestion**: Clarify expected server behavior. If server returns empty array for no workspace, the "No vaults available" message may be misleading (should say "Open a workspace folder first").

## Simplification Opportunities (PARETO)

### 1. QuickPickLabelFormatter Could Be Static Utility

- **Current**: `QuickPickLabelFormatter` class with ConfigManagerL1 dependency
- **Alternative**: `TruncationUtil.formatVaultLabel(name: string, path: string, maxLength: number)` as static method. The caller (RegisterVaultHandler) can fetch maxLength once from ConfigManagerL1.
- **Value**: Removes one class, simplifies DI chain. QuickPickLabelFormatter becomes unnecessary abstraction.

**Recommendation**: Keep as-is. The class approach encapsulates the config retrieval, making the handler simpler. This is acceptable.

### 2. FileOpener vs. Extending EditorActions

- **Current**: New `FileOpener` interface + `FileOpenerVSC` implementation
- **Alternative**: Add `openFilePath(path: string)` to existing `EditorActions` interface (EditorActionsVSC already has private implementation)
- **Value**: Reuses existing infrastructure

**Recommendation**: FileOpener as separate interface is BETTER. EditorActions is domain-specific (Notes), while FileOpener is generic. Separate concerns = correct SRP.

## Minor Suggestions

### 1. Use path.join for root.md Path Construction

The plan implies constructing `${vaultPath}/root.md`. Should use `path.join(vaultPath, 'root.md')` or a constant for `root.md` filename for cross-platform compatibility.

### 2. VSCQuickPickMaxLengthProvider from Original Requirements

Original requirements mentioned creating `VSCQuickPickMaxLengthProvider` to wrap config query. The plan instead uses `ConfigManagerL1.getMaxLengthForQuickPickLabel()` directly in `QuickPickLabelFormatter`. This is actually **better** - no need for another wrapper. ConfigManagerL1 already provides this. **Good deviation**.

### 3. Consider Consolidating Choice Labels

For the initial choice picker ("Add existing" vs "Create new"), consider defining choice labels as constants or an enum for consistency and testability.

### 4. Test Coverage for TruncationUtil Edge Cases

Add test case for when `maxLength` is exactly equal to `text.length` (boundary condition).

### 5. Documentation: AsgardFileNameValidator Validation Messages

The plan lists validation rules but should specify user-facing error messages for each rule (e.g., "Vault name cannot contain special characters: < > : \" / \\ | ? *").

## Strengths

1. **Follows Established Patterns**: Mirrors `DeregisterVaultHandler` structure closely, ensuring codebase consistency.

2. **Correct Layer Placement**: Pure utilities in `thorg-core-shared-ts`, config-dependent logic in `thorg-core-ts`, VSCode-specific in `src/vscode`.

3. **Comprehensive Test Strategy**: Test scenarios cover main flows, cancellations, and edge cases using GIVEN/WHEN/THEN structure.

4. **Good Abstraction Choices**: FileOpener and WorkspacePathProvider interfaces enable testability without tight VSCode coupling.

5. **Clear Dependency Sequencing**: Dependency diagram clearly shows parallel vs. sequential implementation steps.

6. **Reasonable Scope**: Does not over-engineer. Creates only necessary abstractions.

## Questions for Clarification (Non-Blocking)

1. **Spaces in vault names**: Plan recommends "no spaces." Is this aligned with server-side validation? Should server enforce this too?

2. **Cancel flow messaging**: Plan shows cancellation message for "Create new" but not for "Add existing" (silent return). Is this intentional asymmetry? DeregisterVaultHandler also silently returns on picker cancel. This is consistent.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Before Implementation

1. **Add explicit error handling strategy** for server calls in RegisterVaultHandler implementation steps (Step 6). Specify:
   - Where to catch errors
   - What message to show users
   - Whether to log (remember: don't log and throw)

2. **Clarify "no workspace" vs. "no unregistered vaults"** messaging for the "Add existing" flow. Either:
   - Check workspace folder exists before calling server
   - Or document that server returns distinguishable results

### Nice-to-Have (Can Address During Implementation)

- Use `path.join` for root.md path
- Define choice labels as constants
- Document validation error messages in AsgardFileNameValidator design

---

*Reviewed by: PLAN_REVIEWER*
*Date: 2026-01-14*
