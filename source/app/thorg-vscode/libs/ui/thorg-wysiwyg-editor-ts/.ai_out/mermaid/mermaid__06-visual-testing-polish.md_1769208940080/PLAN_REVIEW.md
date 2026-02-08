# Plan Review: Task 06 - Visual Testing and Polish

## Executive Summary

The plan is well-structured and appropriately scoped for a testing/validation task. It correctly identifies manual Playwright MCP testing as the methodology (matching project conventions) and focuses on validating existing implementation rather than adding features. The primary concern is that the task spec mentions "Create Playwright tests" and `npm run test:e2e` but the plan explicitly excludes automated e2e tests - this discrepancy needs clarification but is likely the right call given project context.

## Critical Issues (BLOCKERS)

None. The plan is implementable as written.

## Major Concerns

### 1. Discrepancy Between Task Spec and Plan on Automated Tests

**Concern**: The task spec at `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/plan/mermaid/tasks/todo/06-visual-testing-polish.md` mentions:
- "Create Playwright tests for: Rendered diagram appearance, Code edit mode appearance..."
- Verification command: `npm run test:e2e`

The plan explicitly scopes out automated Playwright test files, opting for manual Playwright MCP testing only.

**Verified**: Confirmed `npm run test:e2e` does **not exist** in package.json. The project only has `test` and `test:run` (vitest). The plan's approach is correct.

**Suggestion**: In Phase 6 documentation, note that "Visual testing done via Playwright MCP per project conventions; no automated e2e test infrastructure exists in this project."

### 2. Enter Key Behavior in Code Mode

**Concern**: The plan in Phase 3 states "Enter key (without Shift)" saves and exits code mode. Looking at the implementation in `MermaidDiagramView.tsx` (lines 182-186), this is indeed implemented. However, this is unusual UX for a code editor - users typically expect Enter to create a new line.

**Why**: In multi-line diagram code (which all mermaid diagrams are), Enter-to-save prevents natural editing. Users must use Shift+Enter for every newline, which is non-obvious.

**Suggestion**: This is potentially a Task 04 implementation issue, not a Task 06 planning issue. If testing reveals this is problematic UX, document it as a known limitation or minor fix in Phase 6.

## Simplification Opportunities (PARETO)

### 1. Reduce Diagram Type Examples

**Current**: 8 diagrams (2 flowcharts, sequence, class, state, gantt, pie, error, empty)

**Simpler Alternative**: 5 diagrams (1 flowchart TD, sequence, class, pie, error) covers the critical 80% - flowchart tests node rendering, sequence tests messages, class tests inheritance arrows, pie tests radial layout, error tests error handling. State and Gantt are lower value.

**Value**: Faster execution, smaller DEFAULT_MARKDOWN, still validates core functionality. Accept if time-constrained.

### 2. Consolidate Phases 4-5

**Current**: Separate phases for "Edge Case Testing" and "Theme Consistency Check"

**Simpler Alternative**: Theme consistency can be verified during Phase 2 screenshots. Edge cases (empty, invalid) are already in the examples. Combine into "Visual Verification" phase.

**Value**: Clearer workflow, less overhead. The separation is organizational, not technical.

## Minor Suggestions

1. **Screenshot Location**: Plan mentions saving to `.playwright-mcp/` but should clarify these are for reference only (not automated baseline comparisons).

2. **CSS Class Reference**: The CSS selector reference in Technical Considerations is helpful but includes `.diagram` and `.code` classes that don't appear to be in the actual CSS (reviewed `mermaidDiagram.css`). The actual state is set via class names like `.mermaidDiagram.rendered` not `.mermaidDiagram.diagram`. Verify CSS class references match implementation.

3. **Performance Metrics**: "No visible lag" is subjective. Consider defining as "diagrams render within 2 seconds of page load" to make verification objective.

4. **Escape Key in Code Mode**: Plan mentions testing Escape, but current implementation (line 178-181) prevents default on Escape. Verify this doesn't cause issues with editor or browser behavior.

## Strengths

1. **Correct Scope**: The plan correctly identifies this as a validation task, not a feature task. "Fix minor issues inline" for CSS tweaks is appropriately scoped.

2. **Phase 1 is Minimal Code**: The only code change is adding markdown content to DEFAULT_MARKDOWN. This is low-risk and easily reversible.

3. **Systematic Testing Protocol**: The table of "What to Verify" for each diagram type provides clear, actionable checklist for the Executor.

4. **Edge Cases Covered**: Empty block and invalid syntax are explicitly tested, matching task requirements.

5. **Risk Assessment**: Correctly identifies "Nord theme mismatch" as medium likelihood but low impact - pragmatic acceptance of mermaid's dark theme limitations.

6. **Preserve Existing Examples**: Plan explicitly states to preserve wiki-link/transclusion examples in DEFAULT_MARKDOWN, avoiding visual regressions.

7. **Implementation Already Complete**: The reviewed source files (`MermaidDiagramView.tsx`, `mermaidRenderer.ts`, `mermaidDiagram.css`) show a complete, well-structured implementation that matches the plan's assumptions.

## Verdict

- [x] APPROVED
- [ ] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Verification Complete**: Confirmed `npm run test:e2e` does not exist in package.json. The plan's manual Playwright MCP approach is correct for this project.

**Recommendation**: Proceed with execution. The plan is sound and appropriately scoped for an 80/20 validation task.
