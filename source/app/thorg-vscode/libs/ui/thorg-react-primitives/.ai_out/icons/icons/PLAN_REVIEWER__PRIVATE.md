# PLAN_REVIEWER Private Notes

## Context Gathered

- Read the full implementation plan from PLANNER__PUBLIC.md
- Examined existing Button component pattern (Button.tsx, Button.css, Button.test.tsx)
- Discovered existing folder structure already has:
  - `src/internal/icon/` with CLAUDE.md
  - `src/external/icon/` with CLAUDE.md
  - `src/internal/icon/PapersOverlaidOnEachOtherHasNumber/` (empty folder)
  - `src/external/icon/WikiLinkHasMultipleTargetNotesIcon/` (empty folder)

## Key Observations

### Existing Code Patterns

1. **Button Pattern**:
   - No `BaseButton` component - just `Button` with `variant` prop
   - CSS uses BEM-style: `.button`, `.button--primary`
   - Props extend `ButtonHTMLAttributes<HTMLButtonElement>`
   - Uses `prefers-color-scheme: light` for dark/light mode
   - Tests follow GIVEN/WHEN/THEN BDD pattern

2. **Directory Structure**:
   - Components live in `src/components/ComponentName/`
   - Internal/External icon structure already scaffolded but empty
   - CLAUDE.md files already define naming conventions

### Naming Discrepancy

The plan proposes `StackedPapersWithBadge` but there's already an empty folder named `PapersOverlaidOnEachOtherHasNumber`. These are different names for what appears to be the same concept. The plan name is more concise.

## Review Decision Rationale

### Why APPROVED WITH MINOR REVISIONS (not NEEDS REVISION)

1. The core architecture is sound
2. The issues are naming/organizational, not fundamental design flaws
3. The plan can be implemented with minor adjustments
4. PARETO: The plan delivers 80%+ value without over-engineering

### Why Not Full APPROVED

1. BaseIcon abstraction is premature for single icon MVP
2. Naming discrepancy with existing folder needs resolution
3. Count edge cases not fully specified

## What To Watch During Implementation

- Ensure internal icons have NO semantic naming
- Ensure external icons have NO visual naming
- CSS should live ONLY in internal icons
- External icons are pure composition/delegation

## Questions I Considered But Didn't Raise

1. "Should icons extend SVGAttributes?" - No, keep props minimal and explicit
2. "Should we use CSS Modules?" - No, plain CSS matches Button pattern
3. "What about icon libraries?" - Out of scope, these are custom icons

## Follow-up For PLANNER

None - the required revisions are clear and actionable.
