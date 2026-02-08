# PLANNER Public Decisions - Task 06: Visual Testing and Polish

## Plan Overview

This task validates the Mermaid diagram implementation (Tasks 01-05) through visual testing in DevBootstrapApp.

**Approach**: Add mermaid examples to DEFAULT_MARKDOWN, then systematically verify using Playwright MCP browser tool.

## Key Decisions

### 1. Content Structure
- Mermaid examples added as a new section in DEFAULT_MARKDOWN
- All 6 required diagram types included: flowchart (TD/LR), sequence, class, state, gantt, pie
- Edge cases: empty block and invalid syntax
- Examples kept concise (3-5 nodes each)

### 2. Testing Methodology
- Manual visual testing via Playwright MCP (consistent with project approach)
- No automated e2e test files (not in project scope)
- Systematic screenshot capture for verification

### 3. Scope Boundaries
**In Scope**:
- Adding mermaid content to DevBootstrapApp
- Visual verification of all diagram types
- Minor CSS tweaks if needed for spacing/alignment
- Documenting any discovered issues

**Out of Scope**:
- Creating automated Playwright test files
- Performance benchmarks
- New features or functionality changes

## Files to Modify

| File | Change |
|------|--------|
| `src/dev/DevBootstrapApp.tsx` | Add mermaid examples to DEFAULT_MARKDOWN |

## Verification Checklist

### P0 (Must Pass)
- [ ] Flowchart TD renders correctly
- [ ] Flowchart LR renders correctly
- [ ] Sequence diagram renders correctly
- [ ] Class diagram renders correctly
- [ ] State diagram renders correctly
- [ ] Gantt chart renders correctly
- [ ] Pie chart renders correctly
- [ ] Error state shows message with icon
- [ ] Toggle button switches modes
- [ ] Code edits persist correctly

### P1 (Should Pass)
- [ ] Empty block shows graceful error
- [ ] Styling matches Nord theme
- [ ] No visual regressions in wiki-link/transclusion

## Implementation Plan Location

Detailed implementation plan: `IMPLEMENTATION_PLAN.md`
