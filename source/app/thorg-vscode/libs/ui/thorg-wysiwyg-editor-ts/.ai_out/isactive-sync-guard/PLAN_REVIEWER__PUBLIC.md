# Plan Review: isActive Sync Guard

## Executive Summary

The plan correctly implements the focus-based sync guard pattern from the reference VSCode extension. The approach is simple, proven, and directly maps to production requirements. However, there is **one critical issue**: the plan proposes adding sync guards in DevBootstrapApp, but the current implementation in ThorgMarkdownEditor already has built-in loop prevention via `isProgrammaticUpdate` ref - the guards may be redundant or the plan should clarify this is specifically for demonstrating the production VSCode pattern, not for fixing a real bug.

## Critical Issues (BLOCKERS)

### 1. Potential Redundancy with Existing Loop Prevention

- **Issue:** `ThorgMarkdownEditor` already prevents feedback loops via `isProgrammaticUpdate` ref (lines 31, 42-44, 68-70). The plan adds another layer of loop prevention at the DevBootstrapApp level.

- **Impact:** This could be:
  1. Unnecessary (double-guarding)
  2. Correct (demonstrating production pattern)
  3. Misleading (suggesting the editor needs external guards when it does not)

- **Recommendation:** The plan should explicitly clarify:
  - Whether this is purely for **demonstration/documentation purposes** (showing how VSCode integration will work)
  - OR if there's a real sync issue that the existing `isProgrammaticUpdate` doesn't handle

  Add a section in Part 1 titled "Motivation" that states: "This guard is for demonstrating the production VSCode integration pattern, not for fixing a functional bug - ThorgMarkdownEditor already handles its own loop prevention internally."

### 2. Guard Logic Inconsistency

- **Issue:** The plan shows inconsistent guard logic:
  - Step 1.4 code snippet: `if (activePanel !== 'vscode') return` for VSCode changes
  - Final Shape section: `if (activePanel === 'wysiwyg') return` for VSCode changes
  - Guard Pattern Summary table: shows `null` allows SYNC for both

- **Impact:** Ambiguity in implementation could lead to bugs or incorrect behavior.

- **Recommendation:** Standardize on one approach. The "Final Shape" version (`if (activePanel === 'wysiwyg') return`) is correct per the reference document pattern. Update Step 1.4 to match.

## Major Concerns

### 1. Missing CSS File for DevVSCEditorEmulator

- **Concern:** Step 1.5 mentions creating `DevBootstrapApp.css` for focus indicators, but there's no mention of where `DevVSCEditorEmulator` gets its styles (`.dev-vsc-editor*` classes are used in the component).

- **Why:** Incomplete style handling could cause visual inconsistency.

- **Suggestion:** Either confirm CSS already exists (it should be in a `.css` file imported by the component) or add a step to verify/create styles.

### 2. Test Case 5 Has Undefined Behavior

- **Concern:** Test case 5 says "behavior is defined (decide: block both or allow both)" but doesn't definitively state the decision, only a recommendation in Open Questions.

- **Why:** Tests should have deterministic expected outcomes at implementation time.

- **Suggestion:** Resolve this in the plan: explicitly state that when `activePanel === null`, both syncs are allowed (matching the recommendation and the reference pattern).

## Simplification Opportunities (PARETO)

### 1. Skip Step 1.2 - No Need to Add onFocus to DevVSCEditorEmulator

- **Current approach:** Add `onFocus` prop to `DevVSCEditorEmulator`, attach to textarea.
- **Simpler alternative:** Use `onFocus` on the `<section>` wrapper in `DevBootstrapApp` (exactly as shown in the Final Shape). The `focusin` event bubbles, so no component modification needed.
- **Value:** One less file to modify, fewer test updates, simpler diff.

### 2. Skip Step 1.6 - Status Indicator in Header

- **Current approach:** Add "Active: {activePanel}" to header.
- **Simpler alternative:** The visual CSS indicator (Step 1.5) already shows which panel is focused.
- **Value:** Having both is redundant. Either keep CSS indicator only (cleaner UI) or header text only (simpler implementation). Pick one.
- **Recommendation:** Keep Step 1.5 (CSS indicator), drop Step 1.6. Visual feedback is more intuitive than text.

### 3. Consider Deferring Part 2 (External Documentation)

- **Current approach:** Create `synchronization-guide.md` as part of this feature.
- **Alternative:** This is orthogonal to the sync guard implementation. Could be a separate task/PR.
- **Value:** Smaller, more focused PR. Documentation can be written once the implementation is stable.
- **Counter-argument:** Having docs alongside implementation ensures they stay in sync.
- **Recommendation:** Keep in plan but mark as "can be split to separate PR if timeline is tight."

## Minor Suggestions

1. **Step 1.3 uses `onFocus` but `onFocusCapture` might be safer** - React's `onFocus` uses bubbling which should work, but if Milkdown stops propagation internally, `onFocusCapture` (capture phase) would be more reliable. Test this.

2. **Consider adding `data-testid` attributes** for easier test targeting of the panels. The current tests rely on text content which is fragile.

3. **The CSS file step (1.5) should specify actual CSS** - The plan says "add visual indicator" but doesn't give specific CSS. At minimum, show a border highlight example.

4. **Playwright testing section says "Manual verification recommended"** - Consider adding at least one automated visual regression test. This repo already has Playwright setup.

## Strengths

1. **Correct pattern identification**: The plan correctly identifies the `_panel.active` pattern from the reference and adapts it appropriately.

2. **Good alternatives analysis**: The "Alternatives considered" section shows thoughtful comparison of approaches.

3. **Clear sequencing**: The dependency diagram in "Dependencies & Sequencing" is helpful and shows parallelization opportunity.

4. **Good risk identification**: The risks table covers realistic concerns (contenteditable focus events, test flakiness).

5. **Well-structured test cases**: The GIVEN/WHEN/THEN test cases are clear and comprehensive.

6. **Documentation updates included**: Updating CLAUDE.md and creating external docs ensures the work is discoverable.

## Verdict

- [ ] APPROVED
- [x] **APPROVED WITH MINOR REVISIONS**
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Changes Before Implementation

1. **Resolve Critical Issue #1**: Add explicit motivation statement clarifying this is for demonstration, not bug fixing.

2. **Resolve Critical Issue #2**: Fix the guard logic inconsistency between Step 1.4 and Final Shape section.

3. **Resolve Major Concern #2**: Explicitly decide and document `null` panel behavior in the testing strategy.

### Recommended Simplifications

- Drop Step 1.2 (use section wrapper instead)
- Drop Step 1.6 (CSS indicator is sufficient)

Once these items are addressed, the plan is ready for implementation.
