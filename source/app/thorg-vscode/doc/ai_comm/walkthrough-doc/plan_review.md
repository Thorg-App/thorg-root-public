# Plan Review - Walkthrough Documentation

## Executive Summary

The plan is technically sound and follows VSCode contribution patterns correctly. However, there are **inconsistencies between the plan and human decisions** that must be resolved before implementation. The plan proposes 6 steps while the human decision requires 10+ steps (comprehensive). Additionally, the first-run detection mechanism already exists and is well-designed, but the plan does not fully integrate with it.

**Recommendation**: NEEDS REVISION - Reconcile plan with decisions, expand step coverage.

---

## Critical Issues (BLOCKERS)

### 1. Step Count Mismatch - Plan vs Decision

- **Issue**: Plan proposes 6 steps, but human decision explicitly requests "B) Comprehensive (10+ steps)" with "light setting mentions" and "visit history filters"
- **Impact**: Plan does not fulfill the stated requirements
- **Recommendation**: Expand the walkthrough to include:
  - Settings introduction (Java path, Machine Name, Thorg Username)
  - Visit History settings (minVisitationFocusTimeMillis, autoUnfocusTtlSeconds)
  - Visual preferences (QuickPick label length)
  - Advanced configuration (log level)
  - Multiple time filter examples for Visit History

### 2. Step Order Mismatch

- **Issue**: Plan shows "Quick Search" before "Visit History" (step 5 vs 6), but human decision specifies Visit History should come **before** Quick Search
- **Impact**: Implementation will not match requirements
- **Recommendation**: Update plan Section 7 to match the revised order from decisions.md:
  1. Welcome to Thorg
  2. Notes: Your Building Blocks
  3. Hierarchical Organization
  4. Vaults and Workspaces
  5. Visit History (moved UP)
  6. Quick Search

### 3. Completion Event Discrepancy

- **Issue**: Plan shows `thorg.search.quick.visited-since.today` for Visit History step, but human decision specifies `thorg.search.quick.visited-since.yesterday`
- **Impact**: Wrong completion event will be registered
- **Recommendation**: Use `thorg.search.quick.visited-since.yesterday` as per decision

---

## Major Concerns

### 1. Phase 4 Auto-Open Implementation Lacks Detail

- **Concern**: The plan says "Locate activation point where `isFirstRun` is available" but does not specify exactly where or how to integrate
- **Why**: The existing `ExtensionRunManagerVSC` already provides `isFirstRun` detection via `getInfo()`, and `markAsRun()` should be called AFTER the walkthrough opens (to prevent re-triggering)
- **Suggestion**: Specify the exact integration point. Based on codebase review:
  - In `Initializer.initialize()`, after `registerCommands()` call
  - Check `ExtensionRunManagerVSC.getInfo().isFirstRun`
  - If true, execute walkthrough command
  - Then call `markAsRun()`
  - Note: `ExtensionRunManagerVSC` needs to be instantiated and made available to `Initializer`

### 2. Missing Test Strategy for Walkthrough-Specific Code

- **Concern**: Plan only mentions "Manual Testing" with no automated test coverage for `OpenWalkthroughCommand`
- **Why**: Project standards require sufficient unit/integration tests
- **Suggestion**: Add unit test for `OpenWalkthroughCommand`:
  - Test that command ID is correct
  - Test that `vscode.commands.executeCommand` is called with correct walkthrough ID
  - Mock `vscode.commands.executeCommand` in vitest

### 3. package.json Manual Edit Warning

- **Concern**: The CLAUDE.md for `thorg-vscode/src` explicitly states "Do NOT manually change commands in package.json. (We use `UpdatePackageCommandsCommand` for that)"
- **Why**: Plan says to manually edit `package.json` for the walkthrough contribution, which conflicts with this guidance
- **Suggestion**: Clarify:
  - The warning applies to `contributes.commands[]` (auto-updated by `PackageJsonCommandsUpdater`)
  - `contributes.walkthroughs[]` is a **new section** and can be manually added since there is no existing updater
  - The `thorg.walkthrough.open` command should still go through `UpdatePackageCommandsCommand`

---

## Simplification Opportunities (PARETO)

### 1. Skip PackageJsonWalkthroughUpdater (Phase 5)

- **Current**: Plan correctly marks Phase 5 as optional/deferred
- **Simpler**: This is the right call. A single static walkthrough does not need programmatic management.
- **Value**: Saves development time, reduces complexity

### 2. Consolidate Markdown Files

- **Current**: Plan proposes separate markdown files per step (`step-welcome.md`, `step-notes.md`, etc.)
- **Alternative**: VSCode walkthroughs can use inline `description` with markdown formatting. For short content, inline descriptions may suffice.
- **Value**: Fewer files to maintain, simpler structure
- **Counter**: External markdown files allow richer content with headings, lists, and command links. Recommend keeping the current approach for comprehensive walkthrough.

### 3. Delay (Phase 4) is Unnecessary

- **Current**: Plan mentions "Consider adding a slight delay (1-2 seconds)"
- **Issue**: This violates the "never use blind delays" principle from CLAUDE.md deep memories
- **Suggestion**: Remove the delay. Open the walkthrough immediately after `registerCommands()`. If the walkthrough needs the server, use the same pattern as server-dependent commands (wrapper that waits for server).

---

## Minor Suggestions

### 1. Directory Name

- Plan uses `media/walkthrough/` but the project does not have a `media/` directory at the root level
- The existing `images/` directory exists for the logo
- **Suggestion**: Consider `resources/walkthrough/` or `media/walkthrough/` - both are valid VSCode conventions

### 2. Command Title Convention

- Plan suggests title: "Thorg/Walkthrough: Open Getting Started"
- Current commands use pattern: "Thorg/Category: Description"
- **Suggestion**: Use "Thorg/Help: Open Getting Started Walkthrough" to align with standard VSCode Help menu patterns

### 3. Walkthrough ID Format

- Plan uses `thorg.walkthrough.gettingStarted`
- This is correct. The full ID will be `thorg.thorg.walkthrough.gettingStarted` (publisher.extension.walkthrough)
- No change needed, just confirming correctness

---

## Strengths

1. **Correct VSCode API usage**: The plan accurately describes the `contributes.walkthroughs` contribution point and `workbench.action.openWalkthrough` command

2. **Phased approach**: Breaking implementation into phases allows incremental delivery and testing

3. **Existing infrastructure leverage**: Plan correctly identifies `ServerIndependentCommandFactory` for command registration

4. **First-run detection exists**: The `ExtensionRunManagerVSC` class already provides robust first-run detection with persistence via VSCode's `globalState`

5. **Good content outline**: The proposed step content aligns with core PKM concepts

6. **Command links format correct**: `[Try Quick Search](command:thorg.search.quick.all)` is the correct markdown format for VSCode walkthroughs

---

## Questions for PLANNER

1. **Comprehensive steps**: What additional 4+ steps beyond the 6 proposed should be included to reach "comprehensive (10+ steps)"? Suggestions:
   - Initial Setup / Settings Overview
   - Java Configuration
   - Machine Name & Thorg Username
   - Visit History Filters (expanded with multiple time options)
   - Troubleshooting / Help Resources

2. **First-run timing**: Should the walkthrough open BEFORE or AFTER the server is ready? Opening before allows immediate onboarding but some commands may not work. Opening after provides full functionality but delays the walkthrough.

3. **Settings mentions**: The decision says "include light setting mentions" - should these be inline within existing steps or separate dedicated steps?

---

## Verdict

- [ ] APPROVED
- [ ] APPROVED WITH MINOR REVISIONS
- [x] NEEDS REVISION
- [ ] REJECTED

### Required Changes Before Implementation

1. **Reconcile step count**: Expand from 6 to 10+ steps as per decision
2. **Fix step order**: Move Visit History before Quick Search
3. **Fix completion event**: Use `visited-since.yesterday` not `visited-since.today`
4. **Add test strategy**: Include unit test plan for `OpenWalkthroughCommand`
5. **Remove delay mention**: Replace with proper async patterns
6. **Clarify first-run integration**: Specify exact location and timing for auto-open

---

## Files Reviewed (Iteration 1)

- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/doc/ai_comm/walkthrough-doc/plan.md`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/doc/ai_comm/walkthrough-doc/decisions.md`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/.ai_out/walkthrough-doc/PLANNER__PUBLIC.md`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/package.json`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/src/vscode/startup/commandFactory/ServerIndependentCommandFactory.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/src/vscode/startup/ExtensionRunInfo/ExtensionRunManagerVSC.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/src/vscode/startup/Initializer.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/src/vscode/startup/NamedCommand.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/src/vscode/commands/logs/CaptureLogsCommand.ts` (reference for command pattern)

---

## Iteration 2 Review

**Date**: 2026-01-19
**Plan Revision**: 2

### Resolved Issues Checklist

#### Critical Issues (BLOCKERS)

- [x] **Step Count**: Plan now has 10 steps (Section 7), meeting the "comprehensive (10+ steps)" requirement
- [x] **Step Order**: Visit History (step 5) now comes BEFORE Quick Search (step 6)
- [x] **Completion Event**: Using `thorg.search.quick.visited-since.yesterday` (not `.today`)

#### Major Concerns

- [x] **Auto-open detail**: Phase 4 now specifies exact integration point (`Initializer.initialize()` after `registerCommands()`), includes code snippets, and explains `ExtensionRunManagerVSC` wiring
- [x] **Test strategy**: Phase 5 added with unit test plan for `OpenWalkthroughCommand`, including GIVEN/WHEN/THEN test structure
- [x] **Delay removed**: Explicitly marked as "REMOVED" in Section 10 - no blind delays
- [x] **package.json clarification**: Section 6 clarifies `contributes.walkthroughs[]` is manual, command goes through `UpdatePackageCommandsCommand`

#### Questions Answered

- [x] **Additional steps**: Four new steps added (Time-Based Filters, Settings Overview, Machine Name & Username, Getting Help)
- [x] **Walkthrough timing**: Decided BEFORE server ready, with rationale (educational content, commands wait via wrapper)
- [x] **Settings mentions**: Decided both inline + one dedicated "Settings Overview" step

### Remaining Concerns

**None.** All previously identified issues have been adequately addressed.

### New Issues Introduced

**None.** The revision does not introduce any new blockers or concerns.

### Minor Observations (Non-blocking)

1. **Command title**: Plan mentions "Thorg/Help: Open Getting Started Walkthrough" in Phase 3 verification, which aligns with my previous suggestion. Good.

2. **Directory structure**: Plan uses `media/walkthrough/` which is a standard VSCode convention. Acceptable.

3. **Open items section**: Section 11 lists helpful implementor reminders (note ID verification, CommandTitleGenerator update, etc.). This shows good planning.

### Strengths of Revised Plan

1. **Clear resolution tracking**: Section 10 explicitly documents how each piece of feedback was addressed
2. **Code snippets**: Phase 4 includes TypeScript code examples for the integration points
3. **Step order rationale**: Section 7 includes explicit rationale for why Visit History precedes Quick Search
4. **Timing decision documented**: Section 6 documents the decision with clear rationale
5. **File structure summary**: Section 8 provides clear overview of all files to be created/modified

---

## Final Verdict

- [x] **APPROVED**
- [ ] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Summary

The revised plan (Revision 2) has addressed all critical issues, major concerns, and questions raised in the initial review. The plan is now:

- **Complete**: 10 steps covering comprehensive onboarding
- **Correct**: Step order and completion events match human decisions
- **Detailed**: Exact integration points specified with code snippets
- **Tested**: Unit test strategy included
- **Clean**: No blind delays, proper async patterns

The plan is ready for implementation.
